package com.grishka.itemapi.item;

import com.mojang.rubydung.OriginLogger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Every registered item, by namespaced id and by numeric id. */
public final class ItemRegistry {
    private static final ItemRegistry INSTANCE = new ItemRegistry();

    private final Map<String, Item> byId = new LinkedHashMap<>();
    private final List<Item> byNumericId = new ArrayList<>();

    private ItemRegistry() {
        this.byNumericId.add(null); // numeric id 0 means "no item"
    }

    public static ItemRegistry get() {
        return INSTANCE;
    }

    /** Registers an item and assigns its numeric id. Throws if the id is taken. */
    public synchronized <T extends Item> T register(T item) {
        if (this.byId.containsKey(item.id)) {
            throw new IllegalStateException("Item id already registered: " + item.id);
        }
        item.setNumericId(this.byNumericId.size());
        this.byNumericId.add(item);
        this.byId.put(item.id, item);
        OriginLogger.LOGGER.info("[itemAPI] Registered item " + item.id + " (#" + item.getNumericId() + ")");
        return item;
    }

    public synchronized Item getItem(String id) {
        return this.byId.get(id);
    }

    public synchronized Item getItem(int numericId) {
        return numericId > 0 && numericId < this.byNumericId.size() ? this.byNumericId.get(numericId) : null;
    }

    public synchronized boolean isRegistered(String id) {
        return this.byId.containsKey(id);
    }

    public synchronized List<Item> getItems() {
        return Collections.unmodifiableList(new ArrayList<>(this.byId.values()));
    }
}
