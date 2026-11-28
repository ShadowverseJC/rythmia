package com.example.rythemia;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.rythemia.data.AppDatabase;
import com.example.rythemia.data.Background;
import com.example.rythemia.data.Session;
import com.example.rythemia.databinding.FragmentDashboardBinding;
import com.example.rythemia.practice.DashboardData;
import com.example.rythemia.practice.Progress;
import com.google.android.material.snackbar.Snackbar;

/**
 * Displays user progress and lists rhythm tracks and their exercises in RecyclerViews.
 */
public class DashboardFragment extends Fragment {

    private FragmentDashboardBinding binding;

    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater, ViewGroup container,
            Bundle savedInstanceState
    ) {
        binding = FragmentDashboardBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.starsTotal.setText(getString(R.string.stars_total, Progress.TOTAL_STARS));

        NavController nav = NavHostFragment.findNavController(this);
        binding.appBar.avatar.setOnClickListener(v -> nav.navigate(R.id.action_dashboard_to_profile));

        Session session = new Session(requireContext());
        long userId = session.userId();
        AppDatabase db = AppDatabase.get(requireContext());
        Background.run(() -> DashboardData.load(db, userId), (data, error) -> {
            if (binding == null) {
                return;
            }
            if (error != null) {
                Snackbar.make(binding.getRoot(), R.string.error_load_progress,
                        Snackbar.LENGTH_LONG).show();
            } else if (data == null) {
                // The saved login no longer matches an account
                session.logOut();
                nav.navigate(R.id.action_dashboard_to_login);
            } else {
                showDashboard(data, nav);
            }
        });
    }

    private void showDashboard(DashboardData data, NavController nav) {
        Progress progress = data.progress;
        binding.greeting.setText(getString(R.string.dashboard_greeting, data.user.username));

        int stars = progress.stars();
        binding.rankValue.setText(Progress.rank(stars));
        binding.starsValue.setText(String.valueOf(stars));
        LinearLayout.LayoutParams fill =
                (LinearLayout.LayoutParams) binding.starsProgress.getLayoutParams();
        fill.weight = stars;
        ((LinearLayout) binding.starsProgress.getParent()).setWeightSum(Progress.TOTAL_STARS);
        binding.starsProgress.setLayoutParams(fill);

        binding.categoriesRecycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        CategoryAdapter adapter = new CategoryAdapter(data.categoriesWithExercises, progress, exerciseId -> {
            Bundle args = new Bundle();
            args.putString("exercise_id", exerciseId);
            nav.navigate(R.id.action_dashboard_to_exercise, args);
        });
        binding.categoriesRecycler.setAdapter(adapter);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
