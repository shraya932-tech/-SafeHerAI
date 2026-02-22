package com.safeherai.data;

import android.content.Context;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.safeherai.model.Law;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class LawDataSource {

    private static List<Law> lawList; // Cache the loaded laws

    public static List<Law> getAllLaws(Context context) {
        if (lawList == null) {
            lawList = loadLawsFromJson(context);
        }
        return lawList;
    }

    private static List<Law> loadLawsFromJson(Context context) {
        try {
            InputStream inputStream = context.getAssets().open("laws_india.json");
            InputStreamReader reader = new InputStreamReader(inputStream);

            // The JSON structure is an object with a "sos_contexts" map of lists; flatten it.
            Gson gson = new Gson();
            Type fileType = new TypeToken<LawFile>() {}.getType();
            LawFile lawFile = gson.fromJson(reader, fileType);

            if (lawFile == null || lawFile.sos_contexts == null) {
                return Collections.emptyList();
            }

            List<Law> all = new ArrayList<>();
            for (Map.Entry<String, List<Law>> entry : lawFile.sos_contexts.entrySet()) {
                List<Law> laws = entry.getValue();
                if (laws != null) {
                    all.addAll(laws);
                }
            }
            return all;
        } catch (IOException e) {
            e.printStackTrace();
            // In case of an error (e.g., file not found), return an empty list.
            return Collections.emptyList();
        }
    }

    /**
     * Helper model matching the JSON structure in assets/laws_india.json
     */
    private static class LawFile {
        Map<String, List<Law>> sos_contexts;
    }
}
