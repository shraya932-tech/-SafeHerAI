package com.safeherai.ui;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.safeherai.R;
import com.safeherai.adapter.SafetyTipAdapter;
import com.safeherai.model.SafetyTip;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class SafetyActionsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_safety_actions);

        RecyclerView recyclerViewSafetyTips = findViewById(R.id.recyclerViewSafetyTips);
        recyclerViewSafetyTips.setLayoutManager(new LinearLayoutManager(this));

        List<SafetyTip> safetyTipList = new ArrayList<>();
        safetyTipList.add(new SafetyTip("Immediate Danger Situations", Arrays.asList(
                "Stay calm and alert",
                "Shout loudly: \"STOP!\" / \"HELP!\"",
                "Do not freeze — move immediately",
                "Use palm, elbow, or knee to defend",
                "Target weak areas (eyes, nose, groin)",
                "Escape and run to a crowded place",
                "Call emergency number 112 immediately",
                "Activate SOS in the app"
        )));
        safetyTipList.add(new SafetyTip("Travel Safety (Day & Night)", Arrays.asList(
                "Share live location with trusted contact",
                "Avoid isolated routes, especially at night",
                "Sit near driver/conductor in public transport",
                "Verify cab number and driver details",
                "Avoid using earphones in unknown areas",
                "Cancel ride if you feel uncomfortable",
                "Trust your instincts — don’t ignore fear"
        )));
        safetyTipList.add(new SafetyTip("Digital & Online Safety", Arrays.asList(
                "Never share OTP or personal details",
                "Block and report abusive users",
                "Avoid clicking unknown links",
                "Save screenshots of harassment",
                "Use strong passwords",
                "Do not accept unknown video calls",
                "Report cyber crimes immediately"
        )));
        safetyTipList.add(new SafetyTip("Daily Preventive Habits", Arrays.asList(
                "Keep phone battery above 20%",
                "Add emergency contacts in the app",
                "Enable SOS shortcut (power button)",
                "Inform family about travel plans",
                "Carry minimal cash and valuables",
                "Practice basic self-defence moves",
                "Keep emergency numbers memorized"
        )));

        SafetyTipAdapter safetyTipAdapter = new SafetyTipAdapter(safetyTipList);
        recyclerViewSafetyTips.setAdapter(safetyTipAdapter);
    }
}
