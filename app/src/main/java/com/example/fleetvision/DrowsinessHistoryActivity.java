package com.example.fleetvision;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fleetvision.data.AppDatabase;
import com.example.fleetvision.data.DrowsinessRecord;
import com.example.fleetvision.databinding.ActivityDrowsinessHistoryBinding;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DrowsinessHistoryActivity extends AppCompatActivity {

    private ActivityDrowsinessHistoryBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDrowsinessHistoryBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (binding.toolbar != null) {
            setSupportActionBar(binding.toolbar);
            if (getSupportActionBar() != null) {
                getSupportActionBar().setDisplayHomeAsUpEnabled(true);
                binding.toolbar.setNavigationOnClickListener(v -> finish());
            }
        }

        binding.rvHistory.setLayoutManager(new LinearLayoutManager(this));
        
        final HistoryAdapter adapter = new HistoryAdapter(new ArrayList<>());
        binding.rvHistory.setAdapter(adapter);

        AppDatabase.getDatabase(this).drowsinessDao().getAllRecords().observe(this, records -> {
            if (records != null) {
                adapter.updateRecords(records);
            }
        });
    }

    private static class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.ViewHolder> {
        private List<DrowsinessRecord> records;
        private final SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, HH:mm:ss", Locale.getDefault());

        HistoryAdapter(List<DrowsinessRecord> records) {
            this.records = records;
        }

        void updateRecords(List<DrowsinessRecord> newRecords) {
            this.records = newRecords;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(android.R.layout.simple_list_item_2, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            DrowsinessRecord record = records.get(position);
            holder.text1.setText(String.format(Locale.getDefault(), "Status: %s (EAR: %.2f)", record.status, record.earValue));
            holder.text2.setText(sdf.format(new Date(record.timestamp)));
            
            if ("Rest".equals(record.status)) {
                holder.text1.setTextColor(Color.RED);
            } else {
                holder.text1.setTextColor(holder.defaultTextColor);
            }
        }

        @Override
        public int getItemCount() {
            return records.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView text1, text2;
            int defaultTextColor;
            ViewHolder(View view) {
                super(view);
                text1 = view.findViewById(android.R.id.text1);
                text2 = view.findViewById(android.R.id.text2);
                defaultTextColor = text1.getCurrentTextColor();
            }
        }
    }
}
