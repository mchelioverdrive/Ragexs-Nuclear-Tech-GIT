package com.hbm.config;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.hbm.main.MainRegistry;

import net.minecraftforge.common.config.ConfigCategory;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;
import net.minecraftforge.common.config.Property.Type;

/** Forge's file format with RTM's schema, legacy aliases and validation at the point of access. */
public final class RtmConfiguration extends Configuration {
    public static final String VERSION = "1";
    private final boolean strict;
    private final Map<Property, Entry> entries = new LinkedHashMap<>();
    private final Set<String> migratedCategories = new LinkedHashSet<>();
    private final byte[] original;
    private int migrated, replaced;

    public RtmConfiguration(File file, boolean strict) throws IOException {
        super(file, VERSION);
        this.strict = strict;
        Path path = file.toPath();
        original = Files.exists(path) ? Files.readAllBytes(path) : null;
        if(original != null) {
            int expected = CommonConfig.checkReloadStructure(original, strict);
            super.load();
            int actual = 0;
            for(String category : getCategoryNames()) actual += getCategory(category).size();
            if(expected != actual || !Arrays.equals(original, Files.readAllBytes(path)))
                throw new IOException(file + " was incomplete, duplicated, or changed while being read.");
            // Move the existing crater controls before any reader consumes them.
            String oldCrater = "worldgen.structures.hazardous.sellafieldcrater";
            String impactCrater = "worldgen.structures.impactcrater";
            if(hasCategory(oldCrater)) {
                for(String key : getCategory(oldCrater).keySet().toArray(new String[0])) {
                    Property old = removeAlias(oldCrater, key);
                    if(find(impactCrater, key) == null) getCategory(impactCrater).put(key, old);
                }
            }
            String wasteTank = "worldgen.structures.hazardous.wastetank";
            if(hasCategory(wasteTank)) {
                for(String key : getCategory(wasteTank).keySet().toArray(new String[0])) retire(wasteTank, key);
            }
            retire("04_dungeons", "4.12_barrelSpawn");
            String version = getLoadedConfigVersion();
            if(version != null && !VERSION.equals(version))
                throw new IOException(file + " uses unsupported RTM configuration schema " + version + ".");
        }
    }

    @Override public Configuration setCategoryComment(String category, String comment) {
        return super.setCategoryComment(ConfigLayout.category(category, "").toLowerCase(Locale.ROOT), comment);
    }

    /** Forge's constructor calls load and can rename a malformed file before returning. */
    @Override public void load() { }

    @Override public Property get(String category, String key, String defaults, String comment, Type type) {
        Entry entry = entry(category, key);
        prepare(entry, type, defaults == null ? null : new String[]{defaults}, false);
        Property property = super.get(entry.category, entry.key, defaults, comment, type);
        if(property != null) entries.put(property, entry);
        return property;
    }

    @Override public Property get(String category, String key, String[] defaults, String comment, Type type) {
        Entry entry = entry(category, key);
        prepare(entry, type, defaults, true);
        Property property = super.get(entry.category, entry.key, defaults, comment, type);
        if(property != null) entries.put(property, entry);
        return property;
    }

    @Override public Property get(String category, String key, int fallback, String comment, int minimum, int maximum) {
        Entry entry = entry(category, key);
        if(minimum == Integer.MIN_VALUE && maximum == Integer.MAX_VALUE && fallback >= 0) {
            if(entry.category.startsWith("worldgen.ores") || entry.category.startsWith("worldgen.environment")
                || entry.category.startsWith("worldgen.structures") || entry.category.startsWith("worldgen.dungeons")) {
                minimum = 0;
                maximum = entry.key.endsWith("AttemptsPerChunk") ? 1024 : 1000000;
            } else if(entry.category.equals("space.biomes") || entry.category.equals("radiation.craterbiomes") && entry.key.endsWith("Id")) {
                minimum = 0;
                maximum = 255;
            } else if(entry.key.equals("bedrockColtanRollBound") || entry.key.equals("coltanAttemptsPerChunk")
                    || entry.key.equals("schrabOreRate") || entry.key.equals("raidChance")) {
                minimum = 0;
                maximum = entry.key.endsWith("AttemptsPerChunk") ? 1024 : 1000000;
            }
        }
        Property property = super.get(category, key, Math.max(minimum, Math.min(maximum, fallback)), comment, minimum, maximum);
        validateRange(property, property.getInt(), minimum, maximum);
        return property;
    }

    @Override public Property get(String category, String key, double fallback, String comment, double minimum, double maximum) {
        Property property = super.get(category, key, Math.max(minimum, Math.min(maximum, fallback)), comment, minimum, maximum);
        validateRange(property, property.getDouble(), minimum, maximum);
        return property;
    }

    @Override public int getInt(String name, String category, int fallback, int minimum, int maximum, String comment, String languageKey) {
        return get(category, name, fallback, comment, minimum, maximum).setLanguageKey(languageKey).getInt();
    }

    @Override public float getFloat(String name, String category, float fallback, float minimum, float maximum,
                                    String comment, String languageKey) {
        // Forge 1.7.10 serialized getFloat as a string. Preserve that representation for old files.
        Property property = get(category, name, Float.toString(fallback), comment, Type.STRING).setLanguageKey(languageKey);
        property.setMinValue(minimum).setMaxValue(maximum);
        try {
            validateRange(property, Float.parseFloat(property.getString()), minimum, maximum);
        } catch(NumberFormatException ex) {
            invalid(entries.get(property), property.getString(), property.getDefault(), "expected a finite decimal");
            property.set(fallback);
        }
        return Float.parseFloat(property.getString());
    }

    private void validateRange(Property property, double number, double minimum, double maximum) {
        if(!Double.isFinite(number) || number < minimum || number > maximum) {
            invalid(entries.get(property), property.getString(), property.getDefault(), "expected " + minimum + " through " + maximum);
            property.set(property.getDefault());
        }
    }

    private void prepare(Entry entry, Type type, String[] defaults, boolean list) {
        Property current = find(entry.category, entry.key);
        Property alias = takeAlias(entry.category, entry.key, true);
        if(current == null && alias != null) current = moveValue(entry, alias);
        if(!entry.isCanonical()) {
            Property old = takeAlias(entry.oldCategory, entry.oldKey, false);
            if(current == null && old != null) current = moveValue(entry, old);
        }
        if(current == null || defaults == null) return;
        String[] values = current.isList() ? current.getStringList() : new String[]{current.getString()};
        if(current.isList() != list || current.getType() != null && current.getType() != type) {
            invalid(entry, Arrays.toString(values), Arrays.toString(defaults), "expected " + type + (list ? " list" : " scalar"));
            getCategory(entry.category).remove(entry.key);
            return;
        }
        for(String value : values) {
            if(!valid(type, value)) {
                invalid(entry, value, Arrays.toString(defaults), "expected " + type + " value");
                if(list) current.set(defaults);
                else current.set(defaults[0]);
                return;
            }
        }
    }

    private static boolean valid(Type type, String value) {
        try {
            switch(type) {
            case BOOLEAN: return "true".equalsIgnoreCase(value) || "false".equalsIgnoreCase(value);
            case INTEGER: Integer.parseInt(value); return true;
            case DOUBLE: return Double.isFinite(Double.parseDouble(value));
            default: return true;
            }
        } catch(NumberFormatException ex) {
            return false;
        }
    }

    private void invalid(Entry entry, String value, String fallback, String reason) {
        String message = entry.category + "." + entry.key + " = '" + value + "' (" + reason + ")";
        if(strict) throw new IllegalArgumentException(message);
        MainRegistry.logger.warn("RTM configuration {}. Using {}.", message, fallback);
        replaced++;
    }

    public void retire(String category, String key) {
        takeAlias(category.toLowerCase(Locale.ROOT), key, false);
    }

    private Property moveValue(Entry entry, Property original) {
        Property copy = original.isList() ? new Property(entry.key, original.getStringList(), original.getType())
            : new Property(entry.key, original.getString(), original.getType());
        getCategory(entry.category).put(entry.key, copy);
        return copy;
    }

    private Property takeAlias(String category, String key, boolean differentCaseOnly) {
        if(!differentCaseOnly && find(category, key) != null) return removeAlias(category, key);
        for(String path : getCategoryNames()) {
            if(!path.equals(category) && path.equalsIgnoreCase(category) && find(path, key) != null)
                return removeAlias(path, key);
        }
        return null;
    }

    private Property removeAlias(String category, String key) {
        migratedCategories.add(category);
        migrated++;
        return getCategory(category).remove(key);
    }

    private Property find(String category, String key) {
        return hasCategory(category) ? getCategory(category).get(key) : null;
    }

    public void saveValidated() throws IOException {
        for(String category : migratedCategories) prune(category);
        for(Map.Entry<Property, Entry> mapping : entries.entrySet()) describe(mapping.getKey(), mapping.getValue());
        if(original != null && (migrated > 0 || replaced > 0)) {
            Path path = getConfigFile().toPath();
            if(!Arrays.equals(original, Files.readAllBytes(path)))
                throw new IOException(path + " changed before migration could be saved. Restart after saving your edits.");
            Path backup = Files.createTempFile(path.toAbsolutePath().getParent(), path.getFileName() + ".legacy-", ".bak");
            Files.write(backup, original);
            MainRegistry.logger.info("RTM config schema {}: migrated or retired {} legacy values, corrected {} invalid values. Original: {}",
                VERSION, migrated, replaced, backup);
        }
        save();
    }

    private void prune(String path) {
        if(!hasCategory(path)) return;
        ConfigCategory category = getCategory(path);
        if(category.isEmpty() && category.getChildren().isEmpty()) {
            removeCategory(category);
            int split = path.lastIndexOf('.');
            if(split >= 0) prune(path.substring(0, split));
        }
    }

    private void describe(Property property, Entry entry) {
        String description = property.comment == null ? "" : property.comment;
        int annotation = description.lastIndexOf(" [default: ");
        if(annotation >= 0) description = description.substring(0, annotation);
        String defaults = property.isList() ? Arrays.toString(property.getDefaults()) : property.getDefault();
        String[] choices = property.getValidValues();
        String range = "";
        if(property.getType() == Type.BOOLEAN) range = " Values: true or false.";
        else if(choices != null && choices.length != 0) range = " Values: " + String.join(", ", choices) + ".";
        else if(property.getType() == Type.INTEGER || property.getType() == Type.DOUBLE
                || !property.getMinValue().equals("-2147483648") || !property.getMaxValue().equals("2147483647")) {
            range = " Range: " + property.getMinValue() + " through " + property.getMaxValue() + ".";
        }
        boolean runtime = ConfigLayout.isRuntime(entry.category, entry.oldKey);
        String lifecycle = runtime ? " Applies at restart or /rntconfig reload." : " Requires restart.";
        if(entry.category.startsWith("worldgen.")) lifecycle += " Controls future generation.";
        if(entry.category.startsWith("worldgen.ores") && entry.key.endsWith("AttemptsPerChunk"))
            lifecycle += " Higher makes more vein placement attempts; zero skips them.";
        if(entry.category.startsWith("worldgen.ores.bedrock") && entry.key.endsWith("Weight"))
            lifecycle += " Higher increases its share of each applicable pool; zero removes it.";
        property.comment = description + "\nDefault: " + defaults + "." + range + lifecycle;
    }

    private static Entry entry(String category, String key) {
        return new Entry(category.toLowerCase(Locale.ROOT), key,
            ConfigLayout.category(category, key).toLowerCase(Locale.ROOT), ConfigLayout.key(category, key));
    }

    public static Property configuredProperty(Configuration config, String category, String key) {
        Entry entry = config instanceof RtmConfiguration ? entry(category, key) : new Entry(category, key, category, key);
        return config.getCategory(entry.category).get(entry.key);
    }

    private static final class Entry {
        final String oldCategory, oldKey, category, key;
        Entry(String oldCategory, String oldKey, String category, String key) {
            this.oldCategory = oldCategory;
            this.oldKey = oldKey;
            this.category = category;
            this.key = key;
        }
        boolean isCanonical() { return oldCategory.equals(category) && oldKey.equals(key); }
    }
}
