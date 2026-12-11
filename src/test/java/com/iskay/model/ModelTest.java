package com.iskay.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModelTest {

    @TempDir
    Path tmp;

    @Test
    void splitsNameAndExtension() {
        FileEntry file = entry("informe.final.pdf", false);
        assertEquals("informe.final", file.baseName());
        assertEquals("pdf", file.extension());
        assertEquals("informe.final", file.displayName());

        FileEntry hidden = entry(".gitignore", false);
        assertEquals(".gitignore", hidden.baseName());
        assertEquals("", hidden.extension());

        FileEntry dir = entry("v1.2", true);
        assertEquals("[v1.2]", dir.displayName());
        assertEquals("", dir.extension());
    }

    @Test
    void listsParentLinkFirstThenEverything() throws IOException {
        Files.createDirectory(tmp.resolve("dir"));
        Files.writeString(tmp.resolve("a.txt"), "abc");

        List<FileEntry> list = DirectoryLister.list(tmp);

        assertTrue(list.getFirst().parentLink());
        assertEquals(3, list.size());
        FileEntry file = list.stream().filter(e -> e.name().equals("a.txt")).findFirst().orElseThrow();
        assertEquals(3, file.size());
    }

    @Test
    void orderingKeepsParentAndFoldersOnTopEvenWhenReversed() {
        List<FileEntry> list = new ArrayList<>(List.of(
                entry("b.txt", false), entry("zeta", true), entry("A.txt", false),
                FileEntry.parentOf(Path.of("C:\\"), 0), entry("alfa", true)));

        list.sort(FileOrdering.withColumnOrder(null));
        assertEquals(List.of("..", "alfa", "zeta", "A.txt", "b.txt"), names(list));

        Comparator<FileEntry> byNameDesc = Comparator.comparing(FileEntry::name, String.CASE_INSENSITIVE_ORDER).reversed();
        list.sort(FileOrdering.withColumnOrder(byNameDesc));
        assertEquals(List.of("..", "zeta", "alfa", "b.txt", "A.txt"), names(list));
    }

    private static FileEntry entry(String name, boolean dir) {
        return new FileEntry(Path.of(name), name, dir, false, dir ? 0 : 10, 0);
    }

    private static List<String> names(List<FileEntry> list) {
        return list.stream().map(FileEntry::name).toList();
    }
}
