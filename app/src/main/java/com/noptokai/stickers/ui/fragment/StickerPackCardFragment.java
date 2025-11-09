package com.noptokai.stickers.ui.fragment;

import static android.content.ContentResolver.SCHEME_ANDROID_RESOURCE;
import static android.view.View.GONE;
import static android.view.View.VISIBLE;
import static com.noptokai.stickers.provider.CustomStickerContentProvider.METHOD_ADD_TEMP_IMG;
import static com.noptokai.stickers.ui.recyclerview.StickerPreviewAdapter.PICK_STICKERS_BUTTON_IMAGE_URI;
import static com.noptokai.stickers.ui.recyclerview.StickerPreviewAdapter.isSticker;
import static com.noptokai.stickers.ui.viewmodel.StickerPackViewModel.EXTRA_IMAGE;
import static com.noptokai.stickers.ui.viewmodel.StickerPackViewModel.EXTRA_STICKER_PACK_ID;
import static com.noptokai.stickers.util.Constants.DEFAULT_TRAY_IMAGE_FILENAME;
import static com.noptokai.stickers.util.Constants.MIME_TYPE_PNG;

import android.graphics.BlendMode;
import android.graphics.BlendModeColorFilter;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.content.res.ResourcesCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.selection.SelectionTracker;
import androidx.recyclerview.selection.StorageStrategy;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.noptokai.stickers.BuildConfig;
import com.noptokai.stickers.R;
import com.noptokai.stickers.ui.recyclerview.RecyclerViewScrollListener;
import com.noptokai.stickers.ui.recyclerview.StickerPreviewAdapter;
import com.noptokai.stickers.ui.recyclerview.selection.StickerItemDetailsLookup;
import com.noptokai.stickers.ui.recyclerview.selection.UriKeyProvider;
import com.noptokai.stickers.ui.viewmodel.NewStickerPackViewModel;
import com.noptokai.stickers.ui.viewmodel.StickerPackDetailsViewModel;
import com.noptokai.stickers.ui.viewmodel.StickerPackViewModel;
import com.noptokai.stickers.ui.viewmodel.uistate.ImageUiState;
import com.noptokai.stickers.ui.viewmodel.uistate.StickerPackUiState;
import com.noptokai.stickers.ui.viewmodel.uistate.StickerUiState;
import com.noptokai.stickers.ui.viewmodel.uistate.TrayImageUiState;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import lombok.Getter;


public class StickerPackCardFragment extends Fragment {


    public enum Type {CREATE, DETAILS}

    public static final String RAW_RESOURCES_PATH = SCHEME_ANDROID_RESOURCE + "://" + BuildConfig.APPLICATION_ID + "/raw/";
    public static final Uri DEFAULT_TRAY_IMAGE_URI = Uri.parse(RAW_RESOURCES_PATH + R.raw.default_tray_image);
    public static final String EXTRA_CARD_FRAGMENT_TYPE = "card_fragment_type";

    private Type type;
    private StickerPackViewModel viewModel;
    private GridLayoutManager layoutManager;
    @Getter
    private StickerPreviewAdapter stickerPreviewAdapter;
    private RecyclerView.AdapterDataObserver adapterDataObserver;
    private ImageButton trayImageButton;
    private TextView stickerCountTextView;
    private ColorFilter editTextDefaultBgColorFilter;
    private View selectedStickersView;
    private TextView selectedStickersTextView;
    private int stickerWidth;
    private int numColumns;
    @Getter
    private boolean isBeingEdited;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickTrayImage =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), this::pickTrayImageCallBack);

    private final ActivityResultLauncher<PickVisualMediaRequest> pickStickers =
            registerForActivityResult(new ActivityResultContracts.PickMultipleVisualMedia(), this::addPickedStickers);


    public StickerPackCardFragment() {
        super(R.layout.fragment_sticker_pack_card);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        type = getType();
        viewModel = getViewModel();

        EditText packNameEditText = view.findViewById(R.id.pack_name);
        EditText authorEditText = view.findViewById(R.id.author);
        CheckBox animationCheckBox = view.findViewById(R.id.animation);
        editTextDefaultBgColorFilter = packNameEditText.getBackground().getColorFilter();
        trayImageButton = view.findViewById(R.id.tray_image);
        stickerCountTextView = view.findViewById(R.id.sticker_count);
        selectedStickersTextView = view.findViewById(R.id.selected_stickers_text_view);

        initAdapter(view);
        initFragment(packNameEditText, authorEditText, animationCheckBox);

        viewModel.savedTempSticker().observe(getViewLifecycleOwner(), this::handleSavedTempSticker);
        viewModel.savedTempTrayImage().observe(getViewLifecycleOwner(), this::handleSavedTempTrayImage);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (stickerPreviewAdapter != null && adapterDataObserver != null) {
            stickerPreviewAdapter.unregisterAdapterDataObserver(adapterDataObserver);
        }
    }

    public ArrayList<Uri> getStickerUriList() {
        return (ArrayList<Uri>) stickerPreviewAdapter.getStickerUris().stream().filter(StickerPreviewAdapter::isSticker).collect(Collectors.toList());
    }

    public void enableEditing() {
        enableInputViews(
                requireView().findViewById(R.id.pack_name),
                requireView().findViewById(R.id.author),
                requireView().findViewById(R.id.animation)
        );
        addPickStickersButton();
        stickerPreviewAdapter.setSelectionAllowed(true);
    }

    public void disableEditing() {
        disableInputViews(
                requireView().findViewById(R.id.pack_name),
                requireView().findViewById(R.id.author),
                requireView().findViewById(R.id.animation)
        );
        removePickStickersButton();
        stickerPreviewAdapter.getSelectionTracker().clearSelection();
        stickerPreviewAdapter.setSelectionAllowed(false);
    }

    public void discardUnsavedChanges() {
        StickerPackUiState stickerPack = viewModel.getStickerPack();
        ((TextView) requireView().findViewById(R.id.pack_name)).setText(stickerPack.getName());
        ((TextView) requireView().findViewById(R.id.author)).setText(stickerPack.getPublisher());
        ((CheckBox) requireView().findViewById(R.id.animation)).setChecked(stickerPack.isAnimatedStickerPack());
        ((ImageButton) requireView().findViewById(R.id.tray_image)).setImageURI(stickerPack.getTrayImage().getUri());
        stickerPreviewAdapter.setStickerUris(stickerPack.getStickers().stream().map(StickerUiState::getUri).collect(Collectors.toList()));
    }

    @NonNull
    private StickerPackViewModel getViewModel() {
        Class<? extends StickerPackViewModel> viewModelClass =
                type == Type.CREATE
                        ? NewStickerPackViewModel.class
                        : StickerPackDetailsViewModel.class;
        return new ViewModelProvider(requireActivity()).get(viewModelClass);
    }

    private SelectionTracker.SelectionObserver<Uri> getSelectionObserver() {
        return new SelectionTracker.SelectionObserver<>() {
            @Override
            public void onItemStateChanged(@NonNull Uri key, boolean selected) {
                super.onItemStateChanged(key, selected);
                if (isBeingEdited && beginningStickerPreviewSelection(selected) && isSticker(key)) {
                    showStickerPreviewMultiSelectLayout();
                } else if (endingStickerPreviewSelection(selected)) {
                    hideStickerPreviewMultiSelectLayout();
                }
            }

            @Override
            public void onSelectionChanged() {
                super.onSelectionChanged();
                if (isBeingEdited) {
                    setSelectedStickersLabel(stickerPreviewAdapter.getSelectionTracker().getSelection().size());
                }
            }
        };
    }

    private void addPickStickersButton() {
        stickerPreviewAdapter.addUri(0, PICK_STICKERS_BUTTON_IMAGE_URI);
    }

    private void removePickStickersButton() {
        stickerPreviewAdapter.removeUri(0, PICK_STICKERS_BUTTON_IMAGE_URI);
    }

    private void enableInputViews(EditText packNameView, EditText authorView, CheckBox animationView) {
        enableEditTextViews(packNameView, authorView);
        setAnimatedCheckboxEnabled(animationView, true);
        trayImageButton.setOnClickListener(this::pickTrayImage);
        isBeingEdited = true;
    }

    private void disableInputViews(EditText packNameView, EditText authorView, CheckBox animationView) {
        disableEditTextViews(packNameView, authorView);
        setAnimatedCheckboxEnabled(animationView, false);
        trayImageButton.setOnClickListener(null);
        isBeingEdited = false;
    }

    private void setAnimatedCheckboxEnabled(CheckBox animationView, boolean enabled) {
        animationView.setEnabled(enabled);
        animationView.setClickable(enabled);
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

    private void pickTrayImage(View v) {
        pickTrayImage.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(new ActivityResultContracts.PickVisualMedia.SingleMimeType(MIME_TYPE_PNG))
                .build());
    }

    private void addPickedStickers(@NonNull List<Uri> uris) {
        viewModel.saveTempStickerFiles(uris);
    }

    private void pickTrayImageCallBack(Uri uri) {
        if (uri != null) {
            try {
                viewModel.saveTempTrayImage(uri);
            } catch (IOException e) {
                Toast.makeText(getContext(), "Couldn't save tray image", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void handleSavedTempSticker(StickerUiState sticker) {
        addToContentProvider(sticker);
        viewModel.addSticker(sticker);
        stickerPreviewAdapter.addPickedSticker(sticker.getUri());
        setStickerCountLabel(viewModel.getStickers().size());
    }

    private void handleSavedTempTrayImage(TrayImageUiState trayImageUiState) {
        addToContentProvider(trayImageUiState);
        viewModel.setTrayImage(trayImageUiState);
        trayImageButton.setImageURI(trayImageUiState.getUri());
    }

    private void removeSelectedStickers(View v) {
        List<StickerUiState> selectedStickers = viewModel.getStickers().stream()
                .filter(sticker -> stickerPreviewAdapter.getSelectionTracker().getSelection().contains(sticker.getUri()))
                .collect(Collectors.toList());
        viewModel.removeStickers(selectedStickers);
        stickerPreviewAdapter.removeStickers(selectedStickers.stream()
                .map(StickerUiState::getUri)
                .collect(Collectors.toList()));
        setStickerCountLabel(viewModel.getStickers().size());
    }

    private <T extends ImageUiState> void addToContentProvider(T image) {
        Bundle bundle = new Bundle();
        bundle.putParcelable(EXTRA_IMAGE, image);
        bundle.putString(EXTRA_STICKER_PACK_ID, viewModel.getStickerPack().getIdentifier());
        requireContext().getContentResolver().call(
                BuildConfig.CONTENT_PROVIDER_AUTHORITY, METHOD_ADD_TEMP_IMG, null, bundle);
    }

    private void initFragment(EditText packNameEditText, EditText authorEditText, CheckBox animationCheckBox) {
        if (type == Type.CREATE) {
            initFragmentForStickerPackCreation(packNameEditText, authorEditText, animationCheckBox);
        } else {
            initFragmentForStickerPackDetails(packNameEditText, authorEditText, animationCheckBox);
        }
        packNameEditText.addTextChangedListener(createTextWatcher(viewModel::setName));
        authorEditText.addTextChangedListener(createTextWatcher(viewModel::setPublisher));
        animationCheckBox.setOnClickListener(v -> viewModel.setIsAnimated(((CheckBox) v).isChecked()));
    }

    private TextWatcher createTextWatcher(Consumer<String> handler) {
        return new TextWatcher() {
            public void afterTextChanged(Editable s) {
                handler.accept(s.toString());
            }

            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }
        };
    }

    private void initFragmentForStickerPackCreation(@NonNull EditText packNameView, @NonNull EditText authorView, @NonNull CheckBox animationView) {
        initDefaultTrayImage();
        setStickerCountLabel(0);
        enableInputViews(packNameView, authorView, animationView);
    }

    private void initFragmentForStickerPackDetails(@NonNull EditText packNameView, @NonNull EditText authorView, @NonNull CheckBox animationView) {
        StickerPackUiState stickerPack = viewModel.getStickerPack();
        packNameView.setText(stickerPack.getName());
        authorView.setText(stickerPack.getPublisher());
        animationView.setChecked(stickerPack.isAnimatedStickerPack());
        trayImageButton.setImageURI(stickerPack.getTrayImage().getUri());
        setStickerCountLabel(stickerPack.getStickers().size());
        disableInputViews(packNameView, authorView, animationView);
    }

    private void initDefaultTrayImage() {
        trayImageButton.setImageResource(R.drawable.default_tray_image_icon);
        TrayImageUiState trayImage = new TrayImageUiState(DEFAULT_TRAY_IMAGE_FILENAME, DEFAULT_TRAY_IMAGE_URI, true);
        viewModel.getStickerPack().setTrayImage(trayImage);
    }

    private RecyclerView initRecyclerView(View v) {
        layoutManager = new GridLayoutManager(getContext(), 1);
        RecyclerView recyclerView = v.findViewById(R.id.sticker_list);
        // Attach an OnGlobalLayoutListener to wait for the view to be measured
        recyclerView.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                int recyclerViewWidth = recyclerView.getWidth();
                if (recyclerViewWidth > 0) {
                    // Remove the listener so it doesn't run again.
                    recyclerView.getViewTreeObserver().removeOnGlobalLayoutListener(this);

                    // Calculate the number of columns with the correct width
                    numColumns = Math.max(1, recyclerViewWidth / stickerWidth);

                    layoutManager = new GridLayoutManager(getActivity(), numColumns);
                    recyclerView.setLayoutManager(layoutManager);
                }
            }
        });
        recyclerView.addOnScrollListener(new RecyclerViewScrollListener());

        selectedStickersView = v.findViewById(R.id.selected_stickers_view);
        v.findViewById(R.id.button_remove_stickers).setOnClickListener(this::removeSelectedStickers);

        return recyclerView;
    }

    private void initAdapter(@NonNull View v) {
        if (stickerPreviewAdapter == null) {
            List<Uri> stickerUris = initAdapterList();
            RecyclerView recyclerView = initRecyclerView(v);
            ImageView expandedStickerPreview = v.findViewById(R.id.sticker_details_expanded_sticker);
            Drawable selectedStickerBorder = ResourcesCompat.getDrawable(getResources(), R.drawable.sticker_border, null);
            assert selectedStickerBorder != null;
            stickerPreviewAdapter = new StickerPreviewAdapter(
                    getLayoutInflater(),
                    expandedStickerPreview,
                    selectedStickerBorder,
                    pickStickers,
                    stickerUris);

            recyclerView.setAdapter(stickerPreviewAdapter);
            stickerPreviewAdapter.setSelectionTracker(buildSelectionTracker(recyclerView), getSelectionObserver());
            stickerPreviewAdapter.registerAdapterDataObserver(getAdapterDataObserver());
            stickerWidth = getResources().getDimensionPixelSize(R.dimen.sticker_pack_details_image_size);
        }
    }

    private void setStickerCountLabel(int stickersCount) {
        stickerCountTextView.setText(
                String.format(
                        getResources().getString(R.string.sticker_count_label),
                        stickersCount,
                        getResources().getQuantityString(R.plurals.stickers, stickersCount)
                )
        );
    }

    private SelectionTracker<Uri> buildSelectionTracker(RecyclerView recyclerView) {
        return new SelectionTracker.Builder<>(
                "id-selection",
                recyclerView,
                new UriKeyProvider(recyclerView),
                new StickerItemDetailsLookup(recyclerView),
                StorageStrategy.createParcelableStorage(Uri.class))
                .build();
    }

    private RecyclerView.AdapterDataObserver getAdapterDataObserver() {
        if (adapterDataObserver == null) {
            adapterDataObserver = new RecyclerView.AdapterDataObserver() {
                @Override
                public void onChanged() {
                    super.onChanged();
                    setStickerCountLabel(getStickerUriList().size());
                }
            };
        }
        return adapterDataObserver;
    }

    private List<Uri> initAdapterList() {
        return type == Type.CREATE ? initAdapterListForPackCreation() : initAdapterListForPackDetails();
    }

    private List<Uri> initAdapterListForPackCreation() {
        return new ArrayList<>(Collections.singletonList(PICK_STICKERS_BUTTON_IMAGE_URI));
    }

    private List<Uri> initAdapterListForPackDetails() {
        return viewModel.getStickerPack().getStickers().stream().map(StickerUiState::getUri).collect(Collectors.toList());
    }

    private boolean beginningStickerPreviewSelection(boolean selected) {
        return selected && hasOneItemSelected(stickerPreviewAdapter.getSelectionTracker());
    }

    private boolean endingStickerPreviewSelection(boolean selected) {
        return !selected && !stickerPreviewAdapter.getSelectionTracker().hasSelection();
    }

    private boolean hasOneItemSelected(SelectionTracker<?> selectionTracker) {
        return selectionTracker.getSelection().size() == 1;
    }

    private void showStickerPreviewMultiSelectLayout() {
        selectedStickersView.setVisibility(VISIBLE);
        setSelectedStickersLabel(0);
    }

    private void setSelectedStickersLabel(int numStickersSelected) {
        selectedStickersTextView.setText(
                String.format(
                        getResources().getString(R.string.stickers_selected_label),
                        numStickersSelected,
                        getResources().getQuantityString(R.plurals.stickers, numStickersSelected),
                        getResources().getQuantityString(R.plurals.selected, numStickersSelected)));
    }

    private void hideStickerPreviewMultiSelectLayout() {
        selectedStickersView.setVisibility(GONE);
    }

    private Type getType() {
        Bundle args = getArguments();
        assert args != null;
        return (Type) args.get(EXTRA_CARD_FRAGMENT_TYPE);
    }

}
