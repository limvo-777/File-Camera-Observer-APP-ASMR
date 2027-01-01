package com.limvo.fileobserver;

import android.os.FileObserver;
import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class MonitorTest {
    @Rule public TemporaryFolder temp = new TemporaryFolder();

    @Test public void pickerAndNotificationPathsRoundTrip() throws IOException {
        File root = temp.getRoot();
        File selected = temp.newFolder("Camera roll", "2021");
        String display = MonitorPaths.relative(root, selected.getPath());
        assertEquals("/Camera roll/2021", display);
        assertEquals(selected, MonitorPaths.resolve(root, display));
        assertEquals(selected, MonitorPaths.resolve(root, selected.getPath()));
    }

    @Test public void emptyInputUsesStorageRoot() throws IOException {
        assertEquals(temp.getRoot(), MonitorPaths.resolve(temp.getRoot(), ""));
    }

    @Test(expected = IOException.class)
    public void traversalCannotEscapeStorage() throws IOException {
        MonitorPaths.resolve(temp.getRoot(), "/../other");
    }

    @Test public void oneSelectedFileGetsItsOwnWatch() throws IOException {
        File item = temp.newFile("report.txt");
        assertEquals(Collections.singleton(item), MonitorPaths.targets(item));
    }

    @Test public void emptyDirectoryIsWatched() throws IOException {
        File item = temp.newFolder("empty");
        assertEquals(Collections.singleton(item), MonitorPaths.targets(item));
    }

    @Test public void nestedDirectoriesAreCoveredOnce() throws IOException {
        File root = temp.getRoot();
        File nested = temp.newFolder("A", "B");
        temp.newFile("A/B/example");
        assertEquals(new HashSet<>(Arrays.asList(root, nested.getParentFile(), nested)),
                MonitorPaths.targets(root));
    }

    @Test public void missingPathHasNoTargets() {
        assertTrue(MonitorPaths.targets(new File(temp.getRoot(), "missing")).isEmpty());
    }

    @Test public void flagsOutsideEventMaskAreIgnored() {
        assertEquals("", FileEvents.describe(0x40000000));
        assertEquals("CREATE", FileEvents.describe(FileObserver.CREATE | 0x40000000));
    }

    @Test public void compositeMasksRetainEveryEvent() {
        assertEquals("ACCESS, MODIFY", FileEvents.describe(FileObserver.ACCESS | FileObserver.MODIFY));
        assertEquals(12, FileEvents.describe(FileObserver.ALL_EVENTS).split(", ").length);
    }
}
