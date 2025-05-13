package com.noptokai.stickers.ui.component;

import static android.content.ContentResolver.SCHEME_ANDROID_RESOURCE;
import static com.noptokai.stickers.ui.StickerPackDetailsActivity.EXTRA_STICKER_PACK_ANIMATION;
import static com.noptokai.stickers.ui.StickerPackDetailsActivity.EXTRA_STICKER_PACK_NAME;
import static com.noptokai.stickers.ui.StickerPackDetailsActivity.EXTRA_STICKER_PACK_PUBLISHER;
import static com.noptokai.stickers.ui.StickerPackDetailsActivity.EXTRA_STICKER_PACK_STICKERS_URIS;
import static com.noptokai.stickers.ui.StickerPackDetailsActivity.EXTRA_STICKER_PACK_TRAY_IMAGE_URI;
import static com.noptokai.stickers.ui.component.StickerPreviewAdapter.ADD_STICKERS_BUTTON_IMAGE_URI;
import static com.noptokai.stickers.util.Constants.MIME_TYPE_PNG;

import android.graphics.BlendMode;
import android.graphics.BlendModeColorFilter;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.facebook.drawee.view.SimpleDraweeView;
import com.noptokai.stickers.BuildConfig;
import com.noptokai.stickers.R;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import lombok.Getter;


public class StickerPackCardFragment extends Fragment {


    public static final String RAW_RESOURCES_PATH = SCHEME_ANDROID_RESOURCE + "://" + BuildConfig.APPLICATION_ID + "/raw/";
    public static final Uri DEFAULT_TRAY_IMAGE_URI = Uri.parse(RAW_RESOURCES_PATH + R.raw.default_tray_image);

    private RecyclerView recyclerView;
    private GridLayoutManager layoutManager;
    private StickerPreviewAdapter stickerPreviewAdapter;
    private ImageButton trayImageButton;
    private TextView packSizeTextView;
    private ColorFilter editTextDefaultBgColorFilter;
    private int numColumns;
    @Getter
    private boolean isEditable;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickTrayImage =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), this::pickTrayImageCallBack);

    private final ActivityResultLauncher<PickVisualMediaRequest> pickStickers =
            registerForActivityResult(
                    new ActivityResultContracts.PickMultipleVisualMedia(),
                    uriList -> stickerPreviewAdapter.pickMultipleStickersCallback(uriList));

    private final ViewTreeObserver.OnGlobalLayoutListener pageLayoutListener = new ViewTreeObserver.OnGlobalLayoutListener() {
        @Override
        public void onGlobalLayout() {
            setNumColumns(recyclerView.getWidth() / recyclerView.getContext().getResources().getDimensionPixelSize(R.dimen.sticker_pack_details_image_size));
        }
    };

    @Getter
    private Uri trayImageUri;

    private final ArrayList<Uri> stickerUris = new ArrayList<>();


    public StickerPackCardFragment() {
        super(R.layout.fragment_sticker_pack_card);
    }


    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        trayImageButton = view.findViewById(R.id.tray_image);
        trayImageButton.setBackground(null);
        packSizeTextView = view.findViewById(R.id.pack_size);

        initProperties(view);
        initRecyclerView(view);
    }

    public ArrayList<Uri> getStickerUriList() {
        return (ArrayList<Uri>) stickerUris.stream().filter(StickerPreviewAdapter::isSticker).collect(Collectors.toList());
    }

    public void enableEditing() {
        enableInputViews(
                requireView().findViewById(R.id.pack_name),
                requireView().findViewById(R.id.author),
                requireView().findViewById(R.id.animation)
        );
        stickerPreviewAdapter.notifyItemInserted(0);
    }

    public void disableEditing() {
        disableInputViews(
                requireView().findViewById(R.id.pack_name),
                requireView().findViewById(R.id.author),
                requireView().findViewById(R.id.animation)
        );
        stickerPreviewAdapter.notifyItemRemoved(0);
    }

    private void initProperties(View view) {
        EditText packNameEditText = view.findViewById(R.id.pack_name);
        EditText authorEditText = view.findViewById(R.id.author);
        CheckBox animationCheckBox = view.findViewById(R.id.animation);

        editTextDefaultBgColorFilter = packNameEditText.getBackground().getColorFilter();;

        if (isStickerPackCreation()) {
            initStickerPackCreationProperties(packNameEditText, authorEditText, animationCheckBox);
        } else {
            initStickerPackDetailsProperties(packNameEditText, authorEditText, animationCheckBox);
        }
    }

    private void initRecyclerView(View view) {
        layoutManager = new GridLayoutManager(getContext(), 1);
        recyclerView = view.findViewById(R.id.sticker_list);
        recyclerView.setLayoutManager(layoutManager);
        recyclerView.getViewTreeObserver().addOnGlobalLayoutListener(pageLayoutListener);
        recyclerView.addOnScrollListener(new RecyclerViewScrollListener());
        initAdapter(view.findViewById(R.id.sticker_details_expanded_sticker));
    }

    private void initStickerPackCreationProperties(@NonNull EditText packNameView, @NonNull EditText authorView, @NonNull CheckBox animationView) {
        trayImageUri = DEFAULT_TRAY_IMAGE_URI;
        assert getActivity() != null;
        trayImageButton.setImageResource(R.drawable.default_tray_image_icon);
        enableInputViews(packNameView, authorView, animationView);
    }

    private void initStickerPackDetailsProperties(@NonNull EditText packNameView, @NonNull EditText authorView, @NonNull CheckBox animationView) {
        Bundle data = getArguments();
        assert data != null;

        packNameView.setText(data.getString(EXTRA_STICKER_PACK_NAME));
        authorView.setText(data.getString(EXTRA_STICKER_PACK_PUBLISHER));
        animationView.setChecked(data.getBoolean(EXTRA_STICKER_PACK_ANIMATION));
        trayImageUri = data.getParcelable(EXTRA_STICKER_PACK_TRAY_IMAGE_URI);
        trayImageButton.setImageURI(trayImageUri);
        List<Uri> stickerUriList = Objects.requireNonNull(data.getParcelableArrayList(EXTRA_STICKER_PACK_STICKERS_URIS));
        stickerUris.addAll(stickerUriList);
        packSizeTextView.setText(String.valueOf(stickerUriList.size()));

        disableInputViews(packNameView, authorView, animationView);
    }

    private void initAdapter(@NonNull SimpleDraweeView expandedStickerView) {
        if (stickerPreviewAdapter == null) {
            stickerPreviewAdapter = new StickerPreviewAdapter(
                    getLayoutInflater(),
                    R.drawable.sticker_error,
                    getResources().getDimensionPixelSize(R.dimen.sticker_pack_details_image_size),
                    getResources().getDimensionPixelSize(R.dimen.sticker_pack_details_image_padding),
                    stickerUris,
                    expandedStickerView,
                    pickStickers,
                    packSizeTextView
            );
            recyclerView.setAdapter(stickerPreviewAdapter);
        }
    }

    private void enableInputViews(EditText packNameView, EditText authorView, CheckBox animationView) {
        enableEditTextViews(packNameView, authorView);
        animationView.setClickable(true);
        trayImageButton.setOnClickListener(this::setPackTrayIcon);
        stickerUris.add(0, ADD_STICKERS_BUTTON_IMAGE_URI);
        isEditable = true;
    }

    private void disableInputViews(EditText packNameView, EditText authorView, CheckBox animationView) {
        disableEditTextViews(packNameView, authorView);
        animationView.setClickable(false);
        trayImageButton.setOnClickListener(null);
        stickerUris.remove(ADD_STICKERS_BUTTON_IMAGE_URI);
        isEditable = false;
    }

    private void enableEditTextViews(EditText packNameView, EditText authorView) {
        setEditTextViewEnabled(packNameView, true);
        setEditTextViewEnabled(authorView, true);
    }

    private void disableEditTextViews(EditText packNameView, EditText authorView) {
        setEditTextViewEnabled(packNameView, false);
        setEditTextViewEnabled(authorView, false);
    }

    private void setEditTextViewEnabled(EditText editTextView, boolean enabled) {
        editTextView.setClickable(enabled);
        editTextView.setCursorVisible(enabled);
        if (enabled) {
            editTextView.setFocusableInTouchMode(true);
            editTextView.setInputType(InputType.TYPE_CLASS_TEXT);
            editTextView.getBackground().setColorFilter(editTextDefaultBgColorFilter);
        } else {
            editTextView.setFocusable(false);
            editTextView.setInputType(InputType.TYPE_NULL);
            editTextView.getBackground().setColorFilter(new BlendModeColorFilter(Color.TRANSPARENT, BlendMode.SRC_IN));
        }
    }

    private void setNumColumns(final int numColumns) {
        if (this.numColumns != numColumns) {
            layoutManager.setSpanCount(numColumns);
            this.numColumns = numColumns;
            if (stickerPreviewAdapter != null) {
                stickerPreviewAdapter.notifyDataSetChanged();
            }
        }
    }

    private void pickTrayImageCallBack(Uri uri) {
        if (uri != null) {
            trayImageUri = uri;
            trayImageButton.setImageURI(uri);
        }
    }

    private void setPackTrayIcon(View v) {
        pickTrayImage.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(new ActivityResultContracts.PickVisualMedia.SingleMimeType(MIME_TYPE_PNG))
                .build());
    }

    private boolean isStickerPackCreation() {
        return getArguments() == null;
    }

}
