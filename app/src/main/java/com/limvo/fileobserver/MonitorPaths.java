package com.limvo.fileobserver;

import java.io.File;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.LinkedHashSet;
import java.util.Set;

final class MonitorPaths {
    private MonitorPaths() {}

    static String relative(File storage, String path) {
        String base = storage.getAbsolutePath();
        if (path == null || path.equals(base)) return "";
        return path.startsWith(base + "/") ? path.substring(base.length()) : path;
    }

    static File resolve(File storage, String input) throws IOException {
        File root = storage.getCanonicalFile();
        File target = new File(root, relative(storage, input)).getCanonicalFile();
        if (!target.equals(root) && !target.getPath().startsWith(root.getPath() + "/")) {
            throw new IOException("Path leaves shared storage");
        }
        return target;
    }

    // A directory watch reports changes to its immediate children. Watching both
    // a file and its parent would generate duplicate records for the same event.
    static Set<File> targets(File selected) {
        Set<File> result = new LinkedHashSet<>();
        if (selected.isFile()) {
            result.add(selected);
        } else if (selected.isDirectory()) {
            ArrayDeque<File> pending = new ArrayDeque<>();
            pending.add(selected);
            while (!pending.isEmpty() && !Thread.currentThread().isInterrupted()) {
                File directory = pending.removeFirst();
                if (!result.add(directory)) continue;
                File[] entries = directory.listFiles();
                if (entries == null) continue;
                for (File child : entries) {
                    if (!child.isDirectory()) continue;
                    try {
                        if (child.equals(child.getCanonicalFile())) pending.addLast(child);
                    } catch (IOException ignored) {
                        // A subdirectory can disappear while the tree is being read.
                    }
                }
            }
        }
        return result;
    }
}
