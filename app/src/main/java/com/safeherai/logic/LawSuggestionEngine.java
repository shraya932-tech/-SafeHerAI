package com.safeherai.logic;

import android.content.Context;
import com.safeherai.model.Law;
import com.safeherai.data.LawDataSource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class LawSuggestionEngine {

    /**
     * Gets a prioritized list of law suggestions based on the situation.
     * @param situation A string representing the trigger (e.g., "SHAKE", "SCREAM").
     * @param context The application context to access data sources.
     * @return A list of up to 3 relevant Law objects, prioritized.
     */
    public static List<Law> getSuggestions(String situation, Context context) {
        List<Law> allLaws = LawDataSource.getAllLaws(context);
        List<Law> suggestions = new ArrayList<>();

        if (allLaws.isEmpty()) {
            return suggestions; // Return empty if laws couldn't be loaded
        }

        if (situation != null) {
            switch (situation) {
                case "SHAKE":
                case "SCREAM":
                case "MANUAL":
                    // For violent, immediate situations, prioritize assault, hurt, and modesty.
                    addLawBySection("IPC Section 354", allLaws, suggestions);
                    addLawBySection("IPC Section 323", allLaws, suggestions);
                    addLawBySection("IPC Section 509", allLaws, suggestions);
                    break;
                case "STALKING_REPORT":
                    // For a reported stalking case, prioritize stalking, online harassment, and modesty.
                    addLawBySection("IPC Section 354D", allLaws, suggestions);
                    addLawBySection("IT Act Section 67", allLaws, suggestions);
                    addLawBySection("IPC Section 509", allLaws, suggestions);
                    break;
                case "WORKPLACE":
                     addLawBySection("POSH Act, 2013", allLaws, suggestions);
                     addLawBySection("IPC Section 354A", allLaws, suggestions);
                     addLawBySection("IPC Section 509", allLaws, suggestions);
                    break;
                default:
                    // Default to a general set of laws.
                    addLawBySection("IPC Section 509", allLaws, suggestions);
                    addLawBySection("IPC Section 354", allLaws, suggestions);
                    addLawBySection("Domestic Violence Act, 2005", allLaws, suggestions);
                    break;
            }
        }

        // If suggestions are still empty, add some general ones.
        if (suggestions.isEmpty()) {
            addLawBySection("IPC Section 509", allLaws, suggestions);
            addLawBySection("CrPC Section 154", allLaws, suggestions);
        }

        return suggestions;
    }

    private static void addLawBySection(String section, List<Law> allLaws, List<Law> suggestions) {
        if (suggestions.size() >= 3) {
            return; // Don't add more than 3 suggestions
        }
        for (Law law : allLaws) {
            if (law.getSection().equalsIgnoreCase(section)) {
                suggestions.add(law);
                return;
            }
        }
    }
}
