package com.mojahid.to_let.ui.rental;

import android.app.Activity;
import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.mojahid.to_let.R;
import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.PermissionConstants;
import com.mojahid.to_let.data.remote.dto.DocumentDto;
import com.mojahid.to_let.data.repository.ApiResult;
import com.mojahid.to_let.data.repository.DocumentRepository;
import com.mojahid.to_let.data.repository.MediaRepository;
import com.mojahid.to_let.ui.bills.FormSheet;
import com.mojahid.to_let.ui.common.CustomToast;
import com.mojahid.to_let.ui.common.UiKit;
import com.mojahid.to_let.util.DateTimeUtils;
import com.mojahid.to_let.util.FileOpener;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.MediaType;
import okhttp3.ResponseBody;

/** Private documents of a property or a rental: list, upload (PDF or image) and download. */
public class DocumentsFragment extends ListScreenFragment {

    private static final String ARG_PROPERTY_ID = "arg_property_id";
    private static final String ARG_BOOKING_ID = "arg_booking_id";

    private String propertyId;
    private String bookingId;
    private DocumentRepository documents;
    private MediaRepository media;
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private Uri chosenFile;
    private FormSheet openSheet;

    private final ActivityResultLauncher<String> filePicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri == null) return;
                chosenFile = uri;
                if (openSheet != null) openSheet.setText("file", getString(R.string.documents_file_chosen));
            });

    public static DocumentsFragment newInstance(@Nullable String propertyId, @Nullable String bookingId) {
        DocumentsFragment fragment = new DocumentsFragment();
        Bundle args = new Bundle();
        args.putString(ARG_PROPERTY_ID, propertyId);
        args.putString(ARG_BOOKING_ID, bookingId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        propertyId = requireArguments().getString(ARG_PROPERTY_ID);
        bookingId = requireArguments().getString(ARG_BOOKING_ID);
        ToLetApplication app = (ToLetApplication) requireContext().getApplicationContext();
        documents = app.getDocumentRepository();
        media = app.getMediaRepository();
        bindHeader(getString(R.string.documents_title), null);
        binding.tvEmpty.setText(R.string.documents_empty);
        load();
    }

    private void load() {
        setLoading(true);
        clearBanner();
        documents.getDocuments(propertyId, bookingId, 1, 50, result -> {
            if (binding == null) return;
            setLoading(false);
            if (result.isSuccess() && result.getData() != null) {
                render(result.getData());
            } else {
                showFailure(result);
            }
        });
    }

    private void render(@NonNull List<DocumentDto> list) {
        Context ctx = requireContext();
        binding.listContainer.removeAllViews();
        if (session().hasPermission(PermissionConstants.DOCUMENT_DOCUMENT_CREATE)) {
            addBlock(UiKit.createButton(ctx, getString(R.string.documents_upload), UiKit.ButtonStyle.PRIMARY,
                    v -> showUploadSheet()));
        }
        binding.tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        boolean canDownload = session().hasPermission(PermissionConstants.DOCUMENT_FILE_VIEW);
        for (DocumentDto doc : list) {
            String sub = kindLabel(doc.getKind()) + " · " + DateTimeUtils.formatDateShort(doc.getCreatedAt());
            addBlock(UiKit.createRow(ctx, R.drawable.ic_document, doc.getTitle(), sub, v -> {
                if (canDownload) open(doc);
            }));
        }
    }

    @NonNull
    private String kindLabel(@Nullable String kind) {
        if ("OWNERSHIP_PROOF".equals(kind)) return getString(R.string.documents_kind_ownership);
        if ("LEASE_AGREEMENT".equals(kind)) return getString(R.string.documents_kind_lease);
        if ("UTILITY_BILL".equals(kind)) return getString(R.string.documents_kind_utility);
        return getString(R.string.documents_kind_other);
    }

    private void showUploadSheet() {
        chosenFile = null;
        boolean forProperty = propertyId != null;
        List<String> kinds = forProperty
                ? Arrays.asList("OWNERSHIP_PROOF", "UTILITY_BILL", "OTHER")
                : Arrays.asList("LEASE_AGREEMENT", "UTILITY_BILL", "OTHER");
        List<String> labels = new ArrayList<>();
        for (String kind : kinds) labels.add(kindLabel(kind));

        FormSheet sheet = new FormSheet(requireContext(), getString(R.string.documents_upload), null);
        openSheet = sheet;
        sheet.onDismissed(() -> openSheet = null);
        sheet.dropdown("kind", getString(R.string.documents_kind_label), labels, kinds, 0);
        sheet.text("title", getString(R.string.documents_title_label), "", null, InputType.TYPE_CLASS_TEXT);
        sheet.pick("file", getString(R.string.documents_file_label), getString(R.string.documents_file_pick),
                () -> filePicker.launch("*/*"));
        sheet.submit(getString(R.string.documents_save), s -> {
            s.clearErrors();
            String title = s.text("title");
            if (title.isEmpty() || title.length() > 120) {
                s.error("title", getString(R.string.documents_title_required));
                return;
            }
            if (chosenFile == null) {
                s.error("file", getString(R.string.documents_file_required));
                return;
            }
            String kind = s.choice("kind");
            s.setBusy(true);
            media.uploadImages(requireContext(), Collections.singletonList(chosenFile), "document", upload -> {
                if (!upload.isSuccess() || upload.getData() == null || upload.getData().isEmpty()) {
                    s.setBusy(false);
                    if (upload.getStatus() != ApiResult.Status.UNAUTHORIZED) s.error(null, upload.getMessage());
                    return;
                }
                documents.createDocument(propertyId, bookingId, kind != null ? kind : "OTHER", title,
                        upload.getData().get(0).getKey(), result -> {
                            s.setBusy(false);
                            if (result.isSuccess()) {
                                s.dismiss();
                                if (binding != null) {
                                    CustomToast.showSuccess(requireContext(), getString(R.string.documents_created));
                                    load();
                                }
                            } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                                s.error(null, result.getMessage());
                            }
                        });
            });
        });
        sheet.show();
    }

    /** The body is a stream: it is read off the main thread, then handed to a viewer. */
    private void open(@NonNull DocumentDto doc) {
        Activity activity = requireActivity();
        CustomToast.showInfo(activity, getString(R.string.documents_downloading));
        documents.downloadFile(doc.getId(), result -> {
            ResponseBody body = result.getData();
            if (!result.isSuccess() || body == null) {
                if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                    CustomToast.showError(activity, result.getMessage());
                }
                return;
            }
            io.execute(() -> {
                try (ResponseBody stream = body) {
                    MediaType type = stream.contentType();
                    String mime = type != null ? type.type() + "/" + type.subtype() : "application/octet-stream";
                    byte[] bytes = stream.bytes();
                    String name = doc.getTitle().replaceAll("[^A-Za-z0-9._-]", "_") + extensionFor(mime);
                    activity.runOnUiThread(() -> {
                        try {
                            FileOpener.open(activity, new FileOpener.Downloaded(name, mime, bytes));
                        } catch (Exception e) {
                            CustomToast.showError(activity, activity.getString(R.string.documents_open_failed));
                        }
                    });
                } catch (Exception e) {
                    activity.runOnUiThread(() ->
                            CustomToast.showError(activity, activity.getString(R.string.documents_open_failed)));
                }
            });
        });
    }

    @NonNull
    private static String extensionFor(@NonNull String mime) {
        switch (mime) {
            case "application/pdf":
                return ".pdf";
            case "image/png":
                return ".png";
            case "image/webp":
                return ".webp";
            case "image/jpeg":
                return ".jpg";
            default:
                return "";
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        io.shutdown();
    }
}
