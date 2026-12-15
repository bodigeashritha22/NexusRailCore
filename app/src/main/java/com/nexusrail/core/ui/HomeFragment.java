package com.nexusrail.core.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.nexusrail.core.databinding.FragmentHomeBinding;
import com.nexusrail.core.ui.admin.AdminDashboardActivity;
import com.nexusrail.core.ui.staff.StaffDashboardActivity;
import com.nexusrail.core.ui.booking.SearchTrainActivity;
import com.nexusrail.core.ui.lostandfound.ReportFoundActivity;
import com.nexusrail.core.ui.lostandfound.ReportLostActivity;
import com.nexusrail.core.utils.SessionManager;
import java.util.Calendar;

public class HomeFragment extends Fragment {

    private FragmentHomeBinding b;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        b = FragmentHomeBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view,
                              @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        setGreeting();
        setupUpcomingTrip();
        setupClickListeners();
        animateDashboard();
    }

    @Override
    public void onResume() {
        super.onResume();
        setGreeting();
    }

    private void setGreeting() {
        SessionManager session = SessionManager.getInstance(requireContext());
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String greeting;
        if (hour < 12)      greeting = "Good morning";
        else if (hour < 17) greeting = "Good afternoon";
        else                greeting = "Good evening";

        b.tvGreeting.setText(greeting + ",");
        b.tvUserName.setText(session.getName() + "!");

        // Load Avatar
        String photoUrl = session.getPhotoUrl();
        if (photoUrl != null && !photoUrl.isEmpty() && !photoUrl.equals("null")) {
            // Check if it's a local drawable resource name (e.g. "avatar1")
            int resId = requireContext().getResources().getIdentifier(
                    photoUrl, "drawable", requireContext().getPackageName());

            if (resId != 0) {
                b.ivUserAvatar.setImageResource(resId);
            } else {
                com.bumptech.glide.Glide.with(this)
                        .load(photoUrl)
                        .placeholder(com.nexusrail.core.R.drawable.ic_default_avatar)
                        .error(com.nexusrail.core.R.drawable.ic_default_avatar)
                        .circleCrop()
                        .into(b.ivUserAvatar);
            }
        } else {
            b.ivUserAvatar.setImageResource(com.nexusrail.core.R.drawable.ic_default_avatar);
        }

        // Women safety note
        if ("female".equalsIgnoreCase(session.getGender())) {
            b.cardWomenNote.setVisibility(View.VISIBLE);
        } else {
            b.cardWomenNote.setVisibility(View.GONE);
        }

        // Admin/Staff visibility
        String role = session.getRole();
        if ("admin".equalsIgnoreCase(role)) {
            b.cardAdminDashboard.setVisibility(View.VISIBLE);
            b.cardStaffPortal.setVisibility(View.GONE);
        } else if ("staff".equalsIgnoreCase(role)) {
            b.cardAdminDashboard.setVisibility(View.GONE);
            b.cardStaffPortal.setVisibility(View.VISIBLE);
        } else {
            b.cardAdminDashboard.setVisibility(View.GONE);
            b.cardStaffPortal.setVisibility(View.GONE);
        }
    }

    private void setupUpcomingTrip() {
        com.nexusrail.core.repository.BookingRepository repo = 
                new com.nexusrail.core.repository.BookingRepository(requireContext());
        
        androidx.lifecycle.MutableLiveData<java.util.List<com.nexusrail.core.model.Ticket>> success = new androidx.lifecycle.MutableLiveData<>();
        androidx.lifecycle.MutableLiveData<String> error = new androidx.lifecycle.MutableLiveData<>();
        
        repo.getMyTickets(success, error);
        
        success.observe(getViewLifecycleOwner(), tickets -> {
            if (tickets != null && !tickets.isEmpty()) {
                // Find first upcoming ticket
                String today = new java.text.SimpleDateFormat("yyyy-MM-dd", 
                        java.util.Locale.getDefault()).format(new java.util.Date());
                com.nexusrail.core.model.Ticket upcoming = null;
                for (com.nexusrail.core.model.Ticket t : tickets) {
                    if ("CONFIRMED".equals(t.getBookingStatus()) && 
                            t.getJourneyDate() != null && t.getJourneyDate().compareTo(today) >= 0) {
                        upcoming = t;
                        break;
                    }
                }
                
                if (upcoming != null) {
                    b.tvUpcomingHeader.setVisibility(View.VISIBLE);
                    b.cardUpcomingTrip.setVisibility(View.VISIBLE);
                    
                    b.tvUpcomingTrainName.setText(upcoming.getTrainName());
                    b.tvUpcomingPNR.setText("PNR: " + upcoming.getPnrNumber());
                    b.tvUpcomingFrom.setText(upcoming.getFromStationCode());
                    b.tvUpcomingTo.setText(upcoming.getToStationCode());
                    b.tvUpcomingDeparture.setText(upcoming.getDeparture());
                    b.tvUpcomingArrival.setText(upcoming.getArrival());
                    b.tvUpcomingDate.setText(upcoming.getJourneyDate());
                    b.tvUpcomingSeat.setText(upcoming.getCoachNumber() + " - " + upcoming.getSeatNumber());

                    com.nexusrail.core.model.Ticket finalUpcoming = upcoming;
                    b.cardUpcomingTrip.setOnClickListener(v -> {
                        Intent intent = new Intent(requireContext(), com.nexusrail.core.ui.tickets.TicketDetailActivity.class);
                        intent.putExtra("ticketId", finalUpcoming.getId());
                        intent.putExtra("pnrNumber", finalUpcoming.getPnrNumber());
                        startActivity(intent);
                    });
                }
            }
        });
    }

    private void animateDashboard() {
        View[] cards = {
                b.cardUpcomingTrip,
                b.cardBookTrain, b.cardMyTickets,
                b.cardReportLost, b.cardReportFound,
                b.cardAdminDashboard, b.cardStaffPortal,
                b.cardWomenNote
        };
        for (int i = 0; i < cards.length; i++) {
            if (cards[i].getVisibility() == View.GONE) continue;
            cards[i].setAlpha(0f);
            cards[i].setScaleX(0.92f);
            cards[i].setScaleY(0.92f);
            cards[i].animate()
                    .alpha(1f).scaleX(1f).scaleY(1f)
                    .setDuration(400)
                    .setStartDelay(i * 70L)
                    .setInterpolator(new OvershootInterpolator(1.1f))
                    .start();
        }
    }

    private void setupClickListeners() {
        b.cardBookTrain.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), SearchTrainActivity.class));
            requireActivity().overridePendingTransition(
                    com.nexusrail.core.R.anim.slide_in_right,
                    com.nexusrail.core.R.anim.slide_out_left);
        });

        b.cardMyTickets.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity())
                        .navigateToTab(com.nexusrail.core.R.id.nav_tickets);
            }
        });

        b.cardReportLost.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), ReportLostActivity.class));
            requireActivity().overridePendingTransition(
                    com.nexusrail.core.R.anim.slide_in_right,
                    com.nexusrail.core.R.anim.slide_out_left);
        });

        b.cardReportFound.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), ReportFoundActivity.class));
            requireActivity().overridePendingTransition(
                    com.nexusrail.core.R.anim.slide_in_right,
                    com.nexusrail.core.R.anim.slide_out_left);
        });

        b.cardAdminDashboard.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), AdminDashboardActivity.class));
            requireActivity().overridePendingTransition(
                    com.nexusrail.core.R.anim.slide_in_right,
                    com.nexusrail.core.R.anim.slide_out_left);
        });

        b.cardStaffPortal.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), StaffDashboardActivity.class));
            requireActivity().overridePendingTransition(
                    com.nexusrail.core.R.anim.slide_in_right,
                    com.nexusrail.core.R.anim.slide_out_left);
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}