package com.mojahid.to_let.ui.rental;

import android.content.Context;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.mojahid.to_let.R;
import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.PermissionConstants;
import com.mojahid.to_let.data.remote.dto.VisitSlotDto;
import com.mojahid.to_let.data.repository.ApiResult;
import com.mojahid.to_let.data.repository.TourRepository;
import com.mojahid.to_let.ui.bills.FormSheet;
import com.mojahid.to_let.ui.common.CustomToast;
import com.mojahid.to_let.ui.common.UiKit;
import com.mojahid.to_let.util.DateTimeUtils;

import java.util.Date;
import java.util.List;

/** Landlord screen: the open visit windows of one flat, with open and remove. */
public class VisitSlotsFragment extends ListScreenFragment {

    private static final String ARG_FLAT_ID = "arg_flat_id";
    private static final String ARG_LABEL = "arg_label";

    private String flatId;
    private TourRepository tours;
    private Date start;
    private Date end;

    public static VisitSlotsFragment newInstance(@NonNull String flatId, @Nullable String label) {
        VisitSlotsFragment fragment = new VisitSlotsFragment();
        Bundle args = new Bundle();
        args.putString(ARG_FLAT_ID, flatId);
        args.putString(ARG_LABEL, label);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Bundle args = requireArguments();
        flatId = args.getString(ARG_FLAT_ID, "");
        tours = ((ToLetApplication) requireContext().getApplicationContext()).getTourRepository();
        bindHeader(getString(R.string.slots_title), args.getString(ARG_LABEL));
        binding.tvEmpty.setText(R.string.slots_empty);
        load();
    }

    private void load() {
        setLoading(true);
        clearBanner();
        tours.getSlots(flatId, 1, 50, result -> {
            if (binding == null) return;
            setLoading(false);
            if (result.isSuccess() && result.getData() != null) {
                render(result.getData());
            } else {
                showFailure(result);
            }
        });
    }

    private void render(@NonNull List<VisitSlotDto> slots) {
        Context ctx = requireContext();
        binding.listContainer.removeAllViews();
        if (session().hasPermission(PermissionConstants.TOUR_SLOT_CREATE)) {
            addBlock(UiKit.createButton(ctx, getString(R.string.slots_add), UiKit.ButtonStyle.PRIMARY,
                    v -> showCreateSheet()));
        }
        binding.tvEmpty.setVisibility(slots.isEmpty() ? View.VISIBLE : View.GONE);
        boolean canDelete = session().hasPermission(PermissionConstants.TOUR_SLOT_DELETE);
        for (VisitSlotDto slot : slots) {
            String title = DateTimeUtils.formatDateTimeShort(slot.getStartsAt())
                    + " - " + DateTimeUtils.formatTimeOnly(slot.getEndsAt());
            addBlock(UiKit.createRow(ctx, R.drawable.ic_calendar, title,
                    canDelete ? getString(R.string.slots_remove) : null,
                    v -> {
                        if (canDelete) confirmRemove(slot);
                    }));
        }
    }

    private void confirmRemove(@NonNull VisitSlotDto slot) {
        new AlertDialog.Builder(requireContext())
                .setMessage(R.string.slots_remove_confirm)
                .setPositiveButton(R.string.slots_remove, (d, w) -> tours.deleteSlot(slot.getId(), result -> {
                    if (binding == null) return;
                    if (result.isSuccess()) {
                        CustomToast.showSuccess(requireContext(), getString(R.string.slots_removed));
                        load();
                    } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                        CustomToast.showError(requireContext(), result.getMessage());
                        load();
                    }
                }))
                .setNegativeButton(R.string.common_cancel_dialog, null)
                .show();
    }

    private void showCreateSheet() {
        start = null;
        end = null;
        FormSheet sheet = new FormSheet(requireContext(), getString(R.string.slots_add), null);
        sheet.pick("start", getString(R.string.slots_start_label), "", () ->
                DateTimePicker.pick(requireContext(), d -> {
                    start = d;
                    sheet.setText("start", DateTimePicker.label(d));
                }));
        sheet.pick("end", getString(R.string.slots_end_label), "", () ->
                DateTimePicker.pick(requireContext(), d -> {
                    end = d;
                    sheet.setText("end", DateTimePicker.label(d));
                }));
        sheet.submit(getString(R.string.slots_save), s -> {
            s.clearErrors();
            if (start == null || end == null) {
                s.error(null, getString(R.string.slots_pick_both));
                return;
            }
            s.setBusy(true);
            tours.createSlot(flatId, DateTimeUtils.toIsoUtc(start), DateTimeUtils.toIsoUtc(end), result -> {
                s.setBusy(false);
                if (result.isSuccess()) {
                    s.dismiss();
                    if (binding != null) {
                        CustomToast.showSuccess(requireContext(), getString(R.string.slots_created));
                        load();
                    }
                } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                    s.error(null, result.getMessage());
                }
            });
        });
        sheet.show();
    }
}
