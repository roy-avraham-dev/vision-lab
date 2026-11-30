package com.royavraham.quiz;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Picks unused questions for a game, spreading them across as many categories as possible.
 * Categories are visited round-robin in a fresh random order every game, so two consecutive
 * questions never share a category unless only one category still has questions left.
 */
public final class QuestionPicker {
    private QuestionPicker() {}

    public static List<Question> pick(List<Question> all, Set<String> usedIds, int count, Random rnd) {
        Map<String, List<Question>> byCategory = new LinkedHashMap<>();
        for (Question q : all) {
            if (usedIds.contains(q.id)) continue;
            List<Question> list = byCategory.get(q.category);
            if (list == null) {
                list = new ArrayList<>();
                byCategory.put(q.category, list);
            }
            list.add(q);
        }

        List<List<Question>> pools = new ArrayList<>(byCategory.values());
        for (List<Question> pool : pools) Collections.shuffle(pool, rnd);
        Collections.shuffle(pools, rnd);

        List<Question> result = new ArrayList<>();
        while (result.size() < count && !pools.isEmpty()) {
            for (int i = 0; i < pools.size() && result.size() < count; i++) {
                List<Question> pool = pools.get(i);
                result.add(pool.remove(pool.size() - 1));
            }
            pools.removeIf(List::isEmpty);
            // Re-shuffle the category order each pass so the pattern doesn't repeat inside a long game,
            // while making sure the next pass doesn't start with the category we just ended on.
            if (pools.size() > 1 && !result.isEmpty()) {
                String last = result.get(result.size() - 1).category;
                Collections.shuffle(pools, rnd);
                if (pools.get(0).get(0).category.equals(last)) {
                    Collections.swap(pools, 0, pools.size() - 1);
                }
            }
        }
        return result;
    }

    public static int countUnused(List<Question> all, Set<String> usedIds) {
        int n = 0;
        for (Question q : all) if (!usedIds.contains(q.id)) n++;
        return n;
    }
}
