package com.example.reportly.admin;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import androidx.appcompat.app.AppCompatActivity;
import com.example.reportly.databinding.ActivityAdminEditQuestionBinding; // Use ViewBinding
import com.example.reportly.R;

public class AdminEditQuestionActivity extends AppCompatActivity {

    private ActivityAdminEditQuestionBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminEditQuestionBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setupSpinnerListener();
    }

    private void setupSpinnerListener() {
        binding.spinnerInputType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                // Get the selected item string from the array
                String selectedType = parent.getItemAtPosition(position).toString();

                // Call a helper method to update the UI
                updateUiForInputType(selectedType);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // Hide the options container if nothing is selected
                binding.optionsContainer.setVisibility(View.GONE);
            }
        });
    }

    private void updateUiForInputType(String inputType) {
        // Based on the string value from your input_types array
        // Show sensitive toggle for ALL question types
        binding.switchSensitive.setVisibility(View.VISIBLE);

        switch (inputType) {
            case "Multiple Choice":
            case "Checkbox":
            case "Dropdown":
                // For any type that requires a list of options, show the container
                binding.optionsContainer.setVisibility(View.VISIBLE);
                break;
            case "Short Text":
            case "Paragraph":
            case "Number":
            case "File Upload":
            case "Date":
            case "Time":
            default:
                // For types that don't have predefined options, hide the container
                binding.optionsContainer.setVisibility(View.GONE);
                break;
        }
    }
}
