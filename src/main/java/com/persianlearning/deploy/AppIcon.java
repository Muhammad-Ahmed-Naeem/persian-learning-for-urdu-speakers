package com.persianlearning.deploy;

import java.awt.Image;
import java.awt.Window;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import javax.swing.ImageIcon;

public final class AppIcon {
    private static final List<Image> ICONS = load();

    private AppIcon() { }

    public static void apply(Window window) {
        window.setIconImages(ICONS);
    }

    private static List<Image> load() {
        List<Image> images = new ArrayList<>();
        for (int size : new int[] {32, 48, 128, 256}) {
            URL resource = AppIcon.class.getResource("/images/app-icon-" + size + ".png");
            if (resource != null) {
                images.add(new ImageIcon(resource).getImage());
            }
        }
        return images;
    }
}
