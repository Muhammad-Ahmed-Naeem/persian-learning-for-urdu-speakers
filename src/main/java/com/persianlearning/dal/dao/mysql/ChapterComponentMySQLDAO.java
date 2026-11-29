package com.persianlearning.dal.dao.mysql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.persianlearning.dal.dao.IChapterComponentDAO;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dto.ChapterComponent;
import com.persianlearning.dto.ComponentType;

public class ChapterComponentMySQLDAO implements IChapterComponentDAO {

    protected Connection getConnection() throws SQLException {
        return MySQLConnectionFactory.getConnection();
    }

    @Override
    public boolean saveStructure(String chapterId, List<ChapterComponent> components) {
        List<ChapterComponent> requested = snapshotStructure(chapterId, components);
        if (requested == null) {
            return false;
        }

        try (Connection connection = getConnection()) {
            connection.setAutoCommit(false);
            try {
                boolean saved = saveLockedStructure(connection, chapterId, requested);
                if (saved) {
                    connection.commit();
                } else {
                    connection.rollback();
                }
                return saved;
            } catch (SQLException | RuntimeException failure) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackFailure) {
                    failure.addSuppressed(rollbackFailure);
                }
                throw failure;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Unable to save the chapter structure.", e);
        }
    }

    private List<ChapterComponent> snapshotStructure(String chapterId, List<ChapterComponent> components) {
        if (chapterId == null || chapterId.trim().isEmpty() || components == null || components.isEmpty()) {
            return null;
        }

        List<ChapterComponent> snapshot = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        Set<ComponentType> types = EnumSet.noneOf(ComponentType.class);
        for (int index = 0; index < components.size(); index++) {
            ChapterComponent component = components.get(index);
            if (component == null || component.getComponentId() == null
                    || component.getComponentId().trim().isEmpty() || component.getType() == null
                    || !chapterId.equals(component.getChapterId()) || component.getOrderIndex() != index
                    || !ids.add(component.getComponentId()) || !types.add(component.getType())) {
                return null;
            }
            snapshot.add(new ChapterComponent(component.getComponentId(), chapterId,
                    component.getType(), index, component.getContent()));
        }
        return snapshot;
    }

    private boolean saveLockedStructure(Connection connection, String chapterId,
                                        List<ChapterComponent> requested) throws SQLException {
        // Serialize structure saves for this chapter and prevent concurrent chapter deletion.
        try (PreparedStatement lock = connection.prepareStatement(
                "SELECT chapter_id FROM chapter WHERE chapter_id = ? FOR UPDATE")) {
            lock.setString(1, chapterId);
            try (ResultSet chapter = lock.executeQuery()) {
                if (!chapter.next()) {
                    return false;
                }
            }
        }

        List<ChapterComponent> existing = loadComponents(connection, chapterId, true);
        Map<ComponentType, ChapterComponent> existingByType = new EnumMap<>(ComponentType.class);
        Map<String, ChapterComponent> existingById = new HashMap<>();
        for (ChapterComponent component : existing) {
            existingByType.put(component.getType(), component);
            existingById.put(component.getComponentId(), component);
        }

        Set<ComponentType> requestedTypes = EnumSet.noneOf(ComponentType.class);
        for (ChapterComponent component : requested) {
            ChapterComponent sameType = existingByType.get(component.getType());
            ChapterComponent sameId = existingById.get(component.getComponentId());
            if ((sameType != null && !sameType.getComponentId().equals(component.getComponentId()))
                    || (sameId != null && sameId.getType() != component.getType())) {
                // A stale or inconsistent candidate must not replace or repurpose a retained ID.
                return false;
            }
            requestedTypes.add(component.getType());
        }

        try (PreparedStatement delete = connection.prepareStatement(
                "DELETE FROM chapter_component WHERE chapter_id = ? AND component_id = ?")) {
            for (ChapterComponent component : existing) {
                if (!requestedTypes.contains(component.getType())) {
                    delete.setString(1, chapterId);
                    delete.setString(2, component.getComponentId());
                    requireSingleRow(delete.executeUpdate());
                }
            }
        }

        // Move retained rows outside both old and final indexes before assigning the final order.
        Set<Integer> occupiedIndexes = new HashSet<>();
        for (ChapterComponent component : existing) {
            occupiedIndexes.add(component.getOrderIndex());
        }
        for (int index = 0; index < requested.size(); index++) {
            occupiedIndexes.add(index);
        }

        String updateSql = "UPDATE chapter_component SET order_index = ? WHERE chapter_id = ? AND component_id = ?";
        String insertSql = "INSERT INTO chapter_component "
                + "(component_id, chapter_id, component_type, order_index, content) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement update = connection.prepareStatement(updateSql);
             PreparedStatement insert = connection.prepareStatement(insertSql)) {
            int temporaryIndex = requested.size();
            for (ChapterComponent component : existing) {
                if (requestedTypes.contains(component.getType())) {
                    while (occupiedIndexes.contains(temporaryIndex)) {
                        temporaryIndex++;
                    }
                    setOrder(update, chapterId, component.getComponentId(), temporaryIndex);
                    occupiedIndexes.add(temporaryIndex++);
                }
            }

            for (ChapterComponent component : requested) {
                if (existingByType.containsKey(component.getType())) {
                    // UC-02 changes order only; content may have changed since the BO read it.
                    setOrder(update, chapterId, component.getComponentId(), component.getOrderIndex());
                } else {
                    insert.setString(1, component.getComponentId());
                    insert.setString(2, chapterId);
                    insert.setString(3, component.getType().name());
                    insert.setInt(4, component.getOrderIndex());
                    insert.setString(5, component.getContent());
                    requireSingleRow(insert.executeUpdate());
                }
            }
        }
        return true;
    }

    private void setOrder(PreparedStatement update, String chapterId, String componentId,
                          int orderIndex) throws SQLException {
        update.setInt(1, orderIndex);
        update.setString(2, chapterId);
        update.setString(3, componentId);
        requireSingleRow(update.executeUpdate());
    }

    private void requireSingleRow(int affectedRows) throws SQLException {
        if (affectedRows != 1) {
            throw new SQLException("A component changed while its structure was being saved.");
        }
    }

    @Override
    public List<ChapterComponent> getComponentsByChapterId(String chapterId) {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            throw new IllegalArgumentException("Chapter ID is required.");
        }

        try (Connection connection = getConnection()) {
            return loadComponents(connection, chapterId, false);
        } catch (SQLException e) {
            throw new DataAccessException("Unable to load the chapter structure.", e);
        }
    }

    static List<ChapterComponent> loadComponents(Connection connection, String chapterId,
                                                 boolean forUpdate) throws SQLException {
        String sql = "SELECT component_id, chapter_id, component_type, order_index, content "
                + "FROM chapter_component WHERE chapter_id = ? ORDER BY order_index ASC"
                + (forUpdate ? " FOR UPDATE" : "");
        List<ChapterComponent> components = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, chapterId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    components.add(readComponent(rows));
                }
            }
            return components;
        }
    }

    private static ChapterComponent readComponent(ResultSet rows) throws SQLException {
        String typeName = rows.getString("component_type");
        ComponentType type;
        try {
            type = ComponentType.valueOf(typeName);
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new SQLException("The saved structure contains an unsupported component type.", e);
        }

        return new ChapterComponent(
                rows.getString("component_id"),
                rows.getString("chapter_id"),
                type,
                rows.getInt("order_index"),
                rows.getString("content"));
    }

    @Override
    public ChapterComponent getComponentById(String id) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Component ID is required.");
        }

        String sql =
                "SELECT component_id, chapter_id, component_type, "
                        + "order_index, content "
                        + "FROM chapter_component "
                        + "WHERE component_id = ?";

        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, id);

            try (ResultSet rows = statement.executeQuery()) {
                if (rows.next()) {
                    return readComponent(rows);
                }
                return null;
            }
        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Unable to retrieve component by ID.",
                    exception
            );
        }
    }
        
    @Override
    public boolean updateComponentContent(String id, String content) {
    	 if (id == null || id.trim().isEmpty()) {
    	        throw new IllegalArgumentException("Component ID is required.");
    	    }
    	    String sql = "UPDATE chapter_component SET content = ? WHERE component_id = ?";
    	    try (Connection connection = getConnection();
    	         PreparedStatement statement = connection.prepareStatement(sql)) {
    	        statement.setString(1, content == null ? "" : content);
    	        statement.setString(2, id);
    	        return statement.executeUpdate() == 1;
    	    } catch (SQLException e) {
    	        throw new DataAccessException("Unable to update component content.", e);
    	    }
    }

    @Override
    public boolean deleteComponent(String id) {
    	 if (id == null || id.trim().isEmpty()) {
    	        throw new IllegalArgumentException("Component ID is required.");
    	    }
    	    String sql = "DELETE FROM chapter_component WHERE component_id = ?";
    	    try (Connection connection = getConnection();
    	         PreparedStatement statement = connection.prepareStatement(sql)) {
    	        statement.setString(1, id);
    	        return statement.executeUpdate() == 1;
    	    } catch (SQLException e) {
    	        throw new DataAccessException("Unable to delete component.", e);
    	    }
    }

    @Override
    public boolean deleteComponentsByChapterId(String chapterId) {
        return true;
    }
}
