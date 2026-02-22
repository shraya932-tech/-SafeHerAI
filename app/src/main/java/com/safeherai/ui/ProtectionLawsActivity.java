package com.safeherai.ui;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.safeherai.R;
import com.safeherai.adapter.LawAdapter;
import com.safeherai.data.LawDataSource;
import com.safeherai.model.Law;

import java.util.List;

public class ProtectionLawsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_protection_laws);

        RecyclerView recyclerViewLaws = findViewById(R.id.recyclerViewLaws);
        recyclerViewLaws.setLayoutManager(new LinearLayoutManager(this));

        // Correct: Load the law list from the centralized data source
        List<Law> lawList = LawDataSource.getAllLaws(this);

        LawAdapter lawAdapter = new LawAdapter(lawList);
        recyclerViewLaws.setAdapter(lawAdapter);
    }
}
