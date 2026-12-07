package com.hbm.config;

import static org.junit.Assert.*;

import java.io.File;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.stream.Stream;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import cpw.mods.fml.relauncher.FMLInjectionData;

public class RtmConfigurationTest {
    @Rule public TemporaryFolder temporary = new TemporaryFolder();

    @Test
    public void migratesZeroAndHonorsExplicitNewEntriesWithoutChangingTheBackup() throws Exception {
        File file = new File(temporary.getRoot(), "hbm.cfg");
        String legacy = "04_dungeons {\n I:4.00_radioSpawn=0\n I:4.04_dungeonSpawn=25\n I:addonSetting=42\n}\n"
            + "worldgen {\n dungeons {\n library {\n I:oneInChunks=0\n }\n }\n}\n";
        Files.write(file.toPath(), legacy.getBytes(StandardCharsets.UTF_8));
        RtmConfiguration first = read(file, false);
        assertEquals(0, radio(first));
        assertEquals(0, library(first));
        first.saveValidated();
        assertEquals("1", read(file, false).getLoadedConfigVersion());
        assertTrue(Files.readAllLines(file.toPath(), StandardCharsets.UTF_8).contains("    I:addonSetting=42"));
        try(Stream<java.nio.file.Path> files = Files.list(temporary.getRoot().toPath())) {
            java.nio.file.Path backup = files.filter(path -> path.toString().endsWith(".bak")).findFirst().get();
            assertArrayEquals(legacy.getBytes(StandardCharsets.UTF_8), Files.readAllBytes(backup));
        }
        byte[] migrated = Files.readAllBytes(file.toPath());
        RtmConfiguration second = read(file, false);
        assertEquals(0, radio(second));
        assertEquals(0, library(second));
        second.saveValidated();
        assertArrayEquals(migrated, Files.readAllBytes(file.toPath()));
    }

    @Test
    public void rejectsMalformedOrOutOfRangeReloadWithoutChangingTheFile() throws Exception {
        File file = new File(temporary.getRoot(), "hbm.cfg");
        byte[] original = "worldgen {\n structures {\n radioStation {\n I:oneInChunks=-2\n }\n }\n}\n".getBytes(StandardCharsets.UTF_8);
        Files.write(file.toPath(), original);
        try {
            radio(read(file, true));
            fail("accepted a negative one-in-N value");
        } catch(IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("oneInChunks"));
        }
        assertArrayEquals(original, Files.readAllBytes(file.toPath()));
    }

    private static int radio(RtmConfiguration config) {
        return config.get(CommonConfig.CATEGORY_DUNGEONS, "4.00_radioSpawn", 500, "Radio station rarity.", 0, 1000).getInt();
    }

    private static int library(RtmConfiguration config) {
        return config.get(CommonConfig.CATEGORY_DUNGEONS, "4.04_dungeonSpawn", 64, "Library dungeon rarity.", 0, 1000).getInt();
    }

    private static RtmConfiguration read(File file, boolean strict) throws Exception {
        Field home = FMLInjectionData.class.getDeclaredField("minecraftHome");
        home.setAccessible(true);
        if(home.get(null) == null) home.set(null, file.getParentFile());
        return new RtmConfiguration(file, strict);
    }
}
