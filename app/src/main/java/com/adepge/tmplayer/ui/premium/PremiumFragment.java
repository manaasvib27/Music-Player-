package com.adepge.tmplayer.ui.premium;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.adepge.tmplayer.R;
import com.adepge.tmplayer.premium.PremiumManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.DateFormat;
import java.util.Date;

/**
 * The "Premium" tab: shows the current plan, the available plans and lets the user
 * subscribe or cancel (demo checkout).
 *
 * @author Manasvi
 */
public class PremiumFragment extends Fragment {

    private PremiumManager premiumManager;
    private TextView statusText;
    private LinearLayout plansContainer;
    private MaterialButton cancelButton;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_premium, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        premiumManager = PremiumManager.getInstance(requireContext());
        statusText = view.findViewById(R.id.premium_status);
        plansContainer = view.findViewById(R.id.plans_container);
        cancelButton = view.findViewById(R.id.cancel_button);

        cancelButton.setOnClickListener(v ->
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle("Cancel Premium?")
                        .setMessage("You will go back to the Free plan (skip limit and ads).")
                        .setPositiveButton("Cancel Premium", (d, w) -> {
                            premiumManager.cancel();
                            refresh();
                        })
                        .setNegativeButton("Keep Premium", null)
                        .show());

        refresh();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (premiumManager != null) refresh();
    }

    /** Re-draws the status text and plan cards from the current plan state. */
    private void refresh() {
        if (premiumManager.isPremium()) {
            PremiumManager.Plan active = premiumManager.getActivePlan();
            String name = active != null ? active.name : "Premium";
            String until = DateFormat.getDateInstance().format(new Date(premiumManager.getExpiry()));
            statusText.setText("You are on " + name + " · " + premiumManager.daysLeft()
                    + " day(s) left (till " + until + ")");
            cancelButton.setVisibility(View.VISIBLE);
        } else {
            statusText.setText("You are on the Free plan");
            cancelButton.setVisibility(View.GONE);
        }

        plansContainer.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (PremiumManager.Plan plan : PremiumManager.PLANS) {
            View card = inflater.inflate(R.layout.item_plan, plansContainer, false);
            ((TextView) card.findViewById(R.id.plan_name)).setText(plan.name);
            ((TextView) card.findViewById(R.id.plan_price)).setText(plan.price);
            ((TextView) card.findViewById(R.id.plan_description)).setText(plan.description);

            MaterialButton button = card.findViewById(R.id.plan_button);
            if (plan.isTrial && premiumManager.isTrialUsed()) {
                button.setText("Trial already used");
                button.setEnabled(false);
            } else {
                button.setText(plan.isTrial ? "Start free trial" : "Get " + plan.name);
                button.setOnClickListener(v -> confirmPurchase(plan));
            }
            plansContainer.addView(card);
        }
    }

    private void confirmPurchase(PremiumManager.Plan plan) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(plan.name + " - " + plan.price)
                .setMessage("This is a demo checkout. No real payment is taken.")
                .setPositiveButton("Confirm", (d, w) -> {
                    if (premiumManager.subscribe(plan)) {
                        Toast.makeText(requireContext(), "Welcome to Premium!", Toast.LENGTH_SHORT).show();
                    }
                    refresh();
                })
                .setNegativeButton("Not now", null)
                .show();
    }
}
