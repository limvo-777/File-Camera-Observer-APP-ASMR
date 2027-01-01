package com.limvo.fileobserver;

import android.os.FileObserver;

final class FileEvents {
    private FileEvents() {}

    static String describe(int mask) {
        StringBuilder result = new StringBuilder();
        for (int bits = mask & FileObserver.ALL_EVENTS; bits != 0; bits &= bits - 1) {
            String label;
            switch (Integer.lowestOneBit(bits)) {
                case FileObserver.OPEN: label = "OPEN"; break;
                case FileObserver.ACCESS: label = "ACCESS"; break;
                case FileObserver.MODIFY: label = "MODIFY"; break;
                case FileObserver.ATTRIB: label = "ATTRIB"; break;
                case FileObserver.CREATE: label = "CREATE"; break;
                case FileObserver.DELETE: label = "DELETE"; break;
                case FileObserver.DELETE_SELF: label = "DELETE_SELF"; break;
                case FileObserver.MOVE_SELF: label = "MOVE_SELF"; break;
                case FileObserver.MOVED_FROM: label = "MOVED_FROM"; break;
                case FileObserver.MOVED_TO: label = "MOVED_TO"; break;
                case FileObserver.CLOSE_WRITE: label = "CLOSE_WRITE"; break;
                case FileObserver.CLOSE_NOWRITE: label = "CLOSE_NOWRITE"; break;
                default: continue;
            }
            if (result.length() > 0) result.append(", ");
            result.append(label);
        }
        return result.toString();
    }
}
