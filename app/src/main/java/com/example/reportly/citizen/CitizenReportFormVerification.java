package com.example.reportly.citizen;

import android.os.Bundle;
import androidx.annotation.Nullable;
import androidx.annotation.NonNull;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import com.example.reportly.R;
import com.example.reportly.databinding.FragmentCitizenReportFormVerificationBinding;

/**
 * <p>A fragment that shows a list of items as a modal bottom sheet.</p>
 * <p>You can show this modal bottom sheet from your activity like this:</p>
 * <pre>
 *     CitizenReportFormVerification.newInstance(30).show(getSupportFragmentManager(), "dialog");
 * </pre>
 */
public class CitizenReportFormVerification extends BottomSheetDialogFragment {

    // TODO: Customize parameter argument names
    private static final String ARG_ITEM_COUNT = "item_count";
private FragmentCitizenReportFormVerificationBinding binding;

    // TODO: Customize parameters
    public static CitizenReportFormVerification newInstance(int itemCount) {
        final CitizenReportFormVerification fragment = new CitizenReportFormVerification();
        final Bundle args = new Bundle();
        args.putInt(ARG_ITEM_COUNT, itemCount);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

      binding = FragmentCitizenReportFormVerificationBinding.inflate(inflater, container, false);
      return binding.getRoot();

    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        final RecyclerView recyclerView = (RecyclerView) view;
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
    }


@Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}