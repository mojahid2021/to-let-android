package com.mojahid.to_let.ui.rental;

import android.content.Context;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.mojahid.to_let.R;
import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.PermissionConstants;
import com.mojahid.to_let.data.remote.dto.InspectionDto;
import com.mojahid.to_let.data.remote.dto.InspectionItemDto;
import com.mojahid.to_let.data.repository.ApiResult;
import com.mojahid.to_let.data.repository.InspectionRepository;
import com.mojahid.to_let.ui.bills.FormSheet;
import com.mojahid.to_let.ui.common.CustomToast;
import com.mojahid.to_let.ui.common.UiKit;
import com.mojahid.to_let.util.DateTimeUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Move-in and move-out inspections of one rental: list, sign, and (for managers) record. */
public class InspectionsFragment extends ListScreenFragment {

    private static final String ARG_BOOKING_ID = "arg_booking_id";
    private static final String ARG_LANDLORD = "arg_landlord";
    private static final int MAX_ITEMS = 30;

    private String bookingId;
    private boolean asLandlord;
    private InspectionRepository inspections;
    private final List<InspectionItemDto> draft = new ArrayList<>();
    private List<InspectionDto> loaded = new ArrayList<>();

    public static InspectionsFragment newInstance(@NonNull String bookingId, boolean asLandlord) {
        InspectionsFragment fragment = new InspectionsFragment();
        Bundle args = new Bundle();
        args.putString(ARG_BOOKING_ID, bookingId);
        args.putBoolean(ARG_LANDLORD, asLandlord);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        bookingId = requireArguments().getString(ARG_BOOKING_ID, "");
        asLandlord = requireArguments().getBoolean(ARG_LANDLORD);
        inspections = ((ToLetApplication) requireContext().getApplicationContext()).getInspectionRepository();
        bindHeader(getString(R.string.inspections_title), null);
        binding.tvEmpty.setText(R.string.inspections_empty);
        load();
    }

    private void load() {
        setLoading(true);
        clearBanner();
        inspections.getInspections(bookingId, 1, 50, result -> {
            if (binding == null) return;
            setLoading(false);
            if (result.isSuccess() && result.getData() != null) {
                loaded = result.getData();
                render();
            } else {
                showFailure(result);
            }
        });
    }

    private void render() {
        Context ctx = requireContext();
        binding.listContainer.removeAllViews();
        if (asLandlord && session().hasPermission(PermissionConstants.INSPECTION_REPORT_CREATE)) {
            renderDraft(ctx);
        }
        binding.tvEmpty.setVisibility(loaded.isEmpty() ? View.VISIBLE : View.GONE);
        boolean canSign = session().hasPermission(PermissionConstants.INSPECTION_REPORT_SIGN);
        for (InspectionDto inspection : loaded) {
            boolean moveIn = "MOVE_IN".equals(inspection.getType());
            String title = getString(moveIn ? R.string.inspections_type_move_in : R.string.inspections_type_move_out)
                    + " · " + DateTimeUtils.formatDateShort(inspection.getCreatedAt());
            boolean mySideOpen = asLandlord
                    ? inspection.getLandlordSignedAt() == null : inspection.getTenantSignedAt() == null;
            StringBuilder body = new StringBuilder();
            for (InspectionItemDto item : inspection.getItems()) {
                body.append(item.getArea()).append(": ").append(conditionLabel(item.getCondition()));
                if (item.getNote() != null && !item.getNote().isEmpty()) body.append(" - ").append(item.getNote());
                body.append('\n');
            }
            if (inspection.getNotes() != null && !inspection.getNotes().isEmpty()) {
                body.append(inspection.getNotes()).append('\n');
            }
            body.append(inspection.getTenantSignedAt() != null
                    ? getString(R.string.inspections_tenant_signed,
                    DateTimeUtils.formatDateShort(inspection.getTenantSignedAt()))
                    : getString(R.string.inspections_unsigned)).append('\n');
            body.append(inspection.getLandlordSignedAt() != null
                    ? getString(R.string.inspections_landlord_signed,
                    DateTimeUtils.formatDateShort(inspection.getLandlordSignedAt()))
                    : getString(R.string.inspections_unsigned));
            boolean signable = canSign && mySideOpen;
            addBlock(UiKit.createRow(ctx, R.drawable.ic_shield_check, title, body.toString(), v -> {
                if (signable) confirmSign(inspection);
            }));
        }
    }

    private void renderDraft(@NonNull Context ctx) {
        addBlock(UiKit.createButton(ctx, getString(R.string.inspections_add_area), UiKit.ButtonStyle.OUTLINE,
                v -> showAreaSheet()));
        for (InspectionItemDto item : draft) {
            addBlock(UiKit.createRow(ctx, R.drawable.ic_plus, item.getArea(),
                    conditionLabel(item.getCondition()) + (item.getNote() != null ? " - " + item.getNote() : ""),
                    v -> { }));
        }
        if (!draft.isEmpty()) {
            addBlock(UiKit.createButton(ctx, getString(R.string.inspections_save), UiKit.ButtonStyle.PRIMARY,
                    v -> showSaveSheet()));
            addBlock(UiKit.createButton(ctx, getString(R.string.inspections_discard), UiKit.ButtonStyle.OUTLINE,
                    v -> {
                        draft.clear();
                        render();
                    }));
        }
    }

    @NonNull
    private String conditionLabel(@Nullable String condition) {
        if ("GOOD".equals(condition)) return getString(R.string.inspections_condition_good);
        if ("FAIR".equals(condition)) return getString(R.string.inspections_condition_fair);
        if ("DAMAGED".equals(condition)) return getString(R.string.inspections_condition_damaged);
        return condition != null ? condition : "";
    }

    private void showAreaSheet() {
        if (draft.size() >= MAX_ITEMS) {
            CustomToast.showError(requireContext(), getString(R.string.inspections_max_items));
            return;
        }
        FormSheet sheet = new FormSheet(requireContext(), getString(R.string.inspections_add_area), null);
        sheet.text("area", getString(R.string.inspections_area_label), "", null, InputType.TYPE_CLASS_TEXT);
        sheet.dropdown("condition", getString(R.string.inspections_condition_label),
                Arrays.asList(getString(R.string.inspections_condition_good),
                        getString(R.string.inspections_condition_fair),
                        getString(R.string.inspections_condition_damaged)),
                Arrays.asList("GOOD", "FAIR", "DAMAGED"), 0);
        sheet.text("note", getString(R.string.inspections_note_label), "", null, InputType.TYPE_CLASS_TEXT);
        sheet.submit(getString(R.string.inspections_add_area), s -> {
            s.clearErrors();
            String area = s.text("area");
            if (area.isEmpty() || area.length() > 100) {
                s.error("area", getString(R.string.inspections_area_required));
                return;
            }
            String condition = s.choice("condition");
            String note = s.text("note");
            draft.add(new InspectionItemDto(area, condition != null ? condition : "GOOD",
                    note.isEmpty() ? null : note, null));
            s.dismiss();
            if (binding != null) render();
        });
        sheet.show();
    }

    private void showSaveSheet() {
        FormSheet sheet = new FormSheet(requireContext(), getString(R.string.inspections_draft_title), null);
        sheet.dropdown("type", getString(R.string.inspections_type_label),
                Arrays.asList(getString(R.string.inspections_type_move_in),
                        getString(R.string.inspections_type_move_out)),
                Arrays.asList("MOVE_IN", "MOVE_OUT"), 0);
        sheet.text("notes", getString(R.string.inspections_notes_label), "", null, InputType.TYPE_CLASS_TEXT);
        sheet.submit(getString(R.string.inspections_save), s -> {
            s.clearErrors();
            if (draft.isEmpty()) {
                s.error(null, getString(R.string.inspections_need_item));
                return;
            }
            String type = s.choice("type");
            s.setBusy(true);
            inspections.createInspection(bookingId, type != null ? type : "MOVE_IN",
                    new ArrayList<>(draft), s.text("notes"), result -> {
                        s.setBusy(false);
                        if (result.isSuccess()) {
                            s.dismiss();
                            draft.clear();
                            if (binding != null) {
                                CustomToast.showSuccess(requireContext(), getString(R.string.inspections_created));
                                load();
                            }
                        } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                            s.error(null, result.getMessage());
                        }
                    });
        });
        sheet.show();
    }

    private void confirmSign(@NonNull InspectionDto inspection) {
        new AlertDialog.Builder(requireContext())
                .setMessage(String.format(Locale.getDefault(), "%s?", getString(R.string.inspections_sign)))
                .setPositiveButton(R.string.inspections_sign, (d, w) ->
                        inspections.signInspection(inspection.getId(), result -> {
                            if (binding == null) return;
                            if (result.isSuccess()) {
                                CustomToast.showSuccess(requireContext(), getString(R.string.inspections_signed_done));
                                load();
                            } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                                CustomToast.showError(requireContext(), result.getMessage());
                                load();
                            }
                        }))
                .setNegativeButton(R.string.common_cancel_dialog, null)
                .show();
    }
}
