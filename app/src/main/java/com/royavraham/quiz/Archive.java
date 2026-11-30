package com.royavraham.quiz;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Persists the ids of every question that was ever shown, in the order they were shown. */
public final class Archive {
    private static final String PREFS = "quiz_archive";
    private static final String KEY = "used_ids";

    private final SharedPreferences prefs;
    private final LinkedHashSet<String> used = new LinkedHashSet<>();

    public Archive(Context ctx) {
        prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String raw = prefs.getString(KEY, "");
        if (!raw.isEmpty()) {
            for (String id : raw.split(",")) if (!id.isEmpty()) used.add(id);
        }
    }

    public Set<String> usedIds() {
        return Collections.unmodifiableSet(used);
    }

    public int size() {
        return used.size();
    }

    public void add(String id) {
        if (used.add(id)) save();
    }

    /** Most recently shown first. */
    public List<String> newestFirst() {
        List<String> list = new ArrayList<>(used);
        Collections.reverse(list);
        return list;
    }

    public void clear() {
        used.clear();
        save();
    }

    private void save() {
        prefs.edit().putString(KEY, String.join(",", used)).apply();
    }
}
