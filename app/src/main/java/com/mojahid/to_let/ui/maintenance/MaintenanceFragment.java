package com.mojahid.to_let.ui.maintenance;

import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.mojahid.to_let.R;
import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.PermissionConstants;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.dto.BookingDto;
import com.mojahid.to_let.data.remote.dto.MaintenanceDto;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.databinding.FragmentListPageBinding;
import com.mojahid.to_let.ui.bills.FormSheet;
import com.mojahid.to_let.ui.common.CustomTextField;
import com.mojahid.to_let.ui.common.UiKit;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Repair requests: the tenant reports and follows their own, the landlord moves a building's requests forward. */
public class MaintenanceFragment extends Fragment {

    private static final String ARG_MINE = "arg_mine";
    private static final int MAX_PHOTOS = 5;
    private static final List<String> PRIORITY_VALUES = Arrays.asList("LOW", "NORMAL", "URGENT");
    private static final List<String> STATUS_ORDER = Arrays.asList("OPEN", "IN_PROGRESS", "RESOLVED", "CLOSED");

    private FragmentListPageBinding binding;
    private MaintenanceViewModel viewModel;
    private MaintenanceAdapter adapter;
    private FormSheet activeSheet;
    private boolean mine;
    private final List<Uri> pickedPhotos = new ArrayList<>();
    private final List<String> propertyIds = new ArrayList<>();

    private final ActivityResultLauncher<PickVisualMediaRequest> photoPicker =
            registerForActivityResult(new ActivityResultContracts.PickMultipleVisualMedia(MAX_PHOTOS), uris -> {
                if (uris == null || uris.isEmpty()) return;
                pickedPhotos.clear();
                pickedPhotos.addAll(uris);
                if (activeSheet != null) {
                    activeSheet.setText("photos", getString(R.string.maintenance_form_photos_count, uris.size()));
                }
            });

    public static MaintenanceFragment newInstance() {
        return new MaintenanceFragment();
    }

    public static MaintenanceFragment newMine() {
        MaintenanceFragment fragment = new MaintenanceFragment();
        Bundle args = new Bundle();
        args.putBoolean(ARG_MINE, true);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentListPageBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        SessionManager session = ((ToLetApplication) requireActivity().getApplication()).getSessionManager();
        mine = getArguments() != null && getArguments().getBoolean(ARG_MINE);
        boolean canView = session.hasPermission(mine
                ? PermissionConstants.MAINTENANCE_MY_REQUESTS_VIEW
                : PermissionConstants.MAINTENANCE_PROPERTY_REQUESTS_VIEW);
        boolean canCreate = mine && session.hasPermission(PermissionConstants.MAINTENANCE_REQUEST_CREATE);
        boolean canUpdate = !mine && session.hasPermission(PermissionConstants.MAINTENANCE_STATUS_UPDATE);

        binding.tvEmpty.setText(canView ? R.string.maintenance_empty : R.string.maintenance_no_permission);
        if (!canView && !canCreate) {
            binding.tvEmpty.setVisibility(View.VISIBLE);
            return;
        }

        viewModel = new ViewModelProvider(this).get(MaintenanceViewModel.class);
        viewModel.setMine(mine);
        adapter = new MaintenanceAdapter(canUpdate ? this::openStatusSheet : null);
        binding.recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recycler.setAdapter(adapter);
        if (canCreate) {
            binding.containerActions.addView(UiKit.createButton(requireContext(),
                    getString(R.string.maintenance_btn_report), UiKit.ButtonStyle.PRIMARY, v -> openReportSheet()));
        }

        viewModel.getLoading().observe(getViewLifecycleOwner(), loading ->
                binding.progress.setVisibility(Boolean.TRUE.equals(loading) ? View.VISIBLE : View.GONE));
        viewModel.getRequests().observe(getViewLifecycleOwner(), list -> {
            adapter.submit(list);
            boolean wantsProperty = !mine && propertyChosen == null;
            binding.tvEmpty.setText(wantsProperty ? R.string.maintenance_pick_property_hint : R.string.maintenance_empty);
            binding.tvEmpty.setVisibility(list.isEmpty() && canView ? View.VISIBLE : View.GONE);
        });
        viewModel.getFeedback().observe(getViewLifecycleOwner(), event -> {
            String message = event != null ? event.getContentIfNotHandled() : null;
            if (message != null) binding.alertBanner.showSuccess(message);
        });
        viewModel.getError().observe(getViewLifecycleOwner(), event -> {
            String message = event != null ? event.getContentIfNotHandled() : null;
            if (message == null) return;
            if (activeSheet != null) {
                activeSheet.setBusy(false);
                activeSheet.error(null, message);
            } else {
                binding.alertBanner.showError(message);
            }
        });
        viewModel.getActionDone().observe(getViewLifecycleOwner(), event -> {
            if (event != null && event.getContentIfNotHandled() != null && activeSheet != null) {
                activeSheet.dismiss();
                activeSheet = null;
                pickedPhotos.clear();
            }
        });
        if (!mine) {
            viewModel.getProperties().observe(getViewLifecycleOwner(), this::showPropertyPicker);
        }
        viewModel.loadInitial(canCreate, canView);
    }

    private String propertyChosen;

    private void showPropertyPicker(@NonNull List<PropertyDto> properties) {
        if (binding.containerActions.getChildCount() > 0) return;
        propertyIds.clear();
        List<String> titles = new ArrayList<>();
        for (PropertyDto property : properties) {
            propertyIds.add(property.getId());
            titles.add(property.getTitle());
        }
        CustomTextField picker = new CustomTextField(requireContext());
        picker.setLabel(getString(R.string.maintenance_pick_property));
        picker.setDropdownItems(titles.toArray(new String[0]));
        picker.setOnDropdownItemClick((parent, v, position, id) -> {
            propertyChosen = propertyIds.get(position);
            viewModel.selectProperty(propertyChosen);
        });
        binding.containerActions.addView(picker);
        binding.tvEmpty.setText(R.string.maintenance_pick_property_hint);
        binding.tvEmpty.setVisibility(View.VISIBLE);
    }

    private void openReportSheet() {
        pickedPhotos.clear();
        List<String> labels = new ArrayList<>();
        List<String> ids = new ArrayList<>();
        labels.add(getString(R.string.bills_add_rental_pick));
        ids.add(null);
        List<BookingDto> rentals = viewModel.getRentals().getValue();
        if (rentals != null) {
            for (BookingDto rental : rentals) {
                String property = rental.getProperty() != null ? rental.getProperty().getTitle() : "";
                String flat = rental.getFlat() != null ? rental.getFlat().getFlatNumber() : "";
                labels.add(getString(R.string.bills_rental_title, property, flat));
                ids.add(rental.getId());
            }
        }
        FormSheet sheet = new FormSheet(requireContext(), getString(R.string.maintenance_btn_report), null)
                .dropdown("rental", getString(R.string.maintenance_form_rental), labels, ids, 0)
                .text("title", getString(R.string.maintenance_form_title), null, null, InputType.TYPE_CLASS_TEXT)
                .text("description", getString(R.string.maintenance_form_description), null, null,
                        InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE)
                .dropdown("priority", getString(R.string.maintenance_form_priority),
                        Arrays.asList(getString(R.string.maintenance_priority_low),
                                getString(R.string.maintenance_priority_normal),
                                getString(R.string.maintenance_priority_urgent)),
                        PRIORITY_VALUES, 1)
                .pick("photos", getString(R.string.maintenance_form_photos),
                        getString(R.string.maintenance_form_photos_none),
                        () -> photoPicker.launch(new PickVisualMediaRequest.Builder()
                                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE).build()))
                .submit(getString(R.string.maintenance_form_submit), s -> {
                    s.clearErrors();
                    String bookingId = s.choice("rental");
                    String title = s.text("title");
                    String description = s.text("description");
                    boolean valid = true;
                    if (bookingId == null) {
                        s.error("rental", getString(R.string.maintenance_err_rental));
                        valid = false;
                    }
                    if (title.isEmpty() || title.length() > 120) {
                        s.error("title", getString(R.string.maintenance_err_title));
                        valid = false;
                    }
                    if (description.isEmpty() || description.length() > 2000) {
                        s.error("description", getString(R.string.maintenance_err_description));
                        valid = false;
                    }
                    if (pickedPhotos.size() > MAX_PHOTOS) {
                        s.error("photos", getString(R.string.maintenance_err_photos));
                        valid = false;
                    }
                    if (!valid) return;
                    s.setBusy(true);
                    viewModel.report(bookingId, title, description, s.choice("priority"), new ArrayList<>(pickedPhotos));
                });
        showSheet(sheet);
    }

    private void openStatusSheet(@NonNull MaintenanceDto request) {
        int current = STATUS_ORDER.indexOf(request.getStatus());
        List<String> values = new ArrayList<>(STATUS_ORDER.subList(Math.max(current, 0) + 1, STATUS_ORDER.size()));
        List<String> labels = new ArrayList<>();
        for (String status : values) labels.add(MaintenanceAdapter.statusLabel(requireContext(), status));
        boolean canCharge = request.getBillId() == null;
        FormSheet sheet = new FormSheet(requireContext(), request.getTitle(), null)
                .dropdown("status", getString(R.string.maintenance_form_status), labels, values, 0)
                .text("assignee", getString(R.string.maintenance_form_assignee), request.getAssignee(), null,
                        InputType.TYPE_CLASS_TEXT)
                .text("cost", getString(R.string.maintenance_form_cost), null, null,
                        InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL)
                .text("note", getString(R.string.maintenance_form_note), request.getResolutionNote(), null,
                        InputType.TYPE_CLASS_TEXT);
        if (canCharge) {
            sheet.dropdown("charge", getString(R.string.maintenance_form_charge),
                    Arrays.asList(getString(R.string.maintenance_no), getString(R.string.maintenance_yes)),
                    Arrays.asList("no", "yes"), 0);
        }
        sheet.submit(getString(R.string.maintenance_form_update_submit), s -> {
            s.clearErrors();
            Double cost = null;
            String costText = s.text("cost");
            if (!costText.isEmpty()) {
                try {
                    double parsed = Double.parseDouble(costText);
                    if (parsed < 0 || Math.abs(parsed * 100 - Math.round(parsed * 100)) > 1e-6) throw new NumberFormatException();
                    cost = parsed;
                } catch (NumberFormatException e) {
                    s.error("cost", getString(R.string.maintenance_err_cost));
                    return;
                }
            }
            boolean charge = canCharge && "yes".equals(s.choice("charge"));
            if (charge && (cost == null || cost <= 0)) {
                s.error("cost", getString(R.string.maintenance_err_charge));
                return;
            }
            s.setBusy(true);
            viewModel.updateStatus(request.getId(), s.choice("status"), s.text("assignee"), cost, s.text("note"), charge);
        });
        showSheet(sheet);
    }

    private void showSheet(@NonNull FormSheet sheet) {
        sheet.onDismissed(() -> {
            if (activeSheet == sheet) activeSheet = null;
        });
        activeSheet = sheet;
        sheet.show();
    }

    @Override
    public void onDestroyView() {
        if (activeSheet != null) {
            activeSheet.dismiss();
            activeSheet = null;
        }
        super.onDestroyView();
        binding = null;
    }
}
