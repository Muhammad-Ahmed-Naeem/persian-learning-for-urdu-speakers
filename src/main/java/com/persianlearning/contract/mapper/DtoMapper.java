package com.persianlearning.contract.mapper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// WP-02: implement this on the server to convert internal models/BOs into flat DTOs before sending over RMI.
// WP-03: can also use this on the client if you need to convert DTOs into UI view models.
public interface DtoMapper<DomainModel, Dto> {

    Dto toDto(DomainModel source);

    default List<Dto> toDtoList(List<DomainModel> sources) {
        if (sources == null || sources.isEmpty()) {
            return Collections.emptyList();
        }
        List<Dto> result = new ArrayList<>(sources.size());
        for (DomainModel item : sources) {
            if (item != null) {
                Dto mapped = toDto(item);
                if (mapped != null) {
                    result.add(mapped);
                }
            }
        }
        return result;
    }
}
