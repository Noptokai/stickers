/*
 * Copyright (c) WhatsApp Inc. and its affiliates.
 * All rights reserved.
 *
 * This source code is licensed under the BSD-style license found in the
 * LICENSE file in the root directory of this source tree.
 */

package com.noptokai.stickers.ui.recyclerview;

import static android.view.View.INVISIBLE;
import static android.view.View.VISIBLE;
import static com.noptokai.stickers.ui.fragment.StickerPackCardFragment.RAW_RESOURCES_PATH;
import static com.noptokai.stickers.util.Constants.MIME_TYPE_WEBP;

import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.recyclerview.selection.SelectionTracker;
import androidx.recyclerview.widget.RecyclerView;

import com.noptokai.stickers.R;

import java.util.List;

import lombok.Getter;
import lombok.Setter;


public class StickerPreviewAdapter extends RecyclerView.Adapter<StickerPreviewViewHolder> {


    public static final Uri PICK_STICKERS_BUTTON_IMAGE_URI = Uri.parse(RAW_RESOURCES_PATH + R.raw.add_stickers_button);
    private static final float EXPANDED_STICKER_PREVIEW_BACKGROUND_ALPHA = 0.2f;
    private static final float SELECTED_STICKER_PREVIEW_ALPHA = 0.7f;
    private static final float STICKER_PREVIEW_MAX_ALPHA = 1f;

    private final LayoutInflater layoutInflater;
    private final ImageView expandedStickerPreview;
    private final Drawable stickerSelectedBorder;
    private final RecyclerView.OnScrollListener hideExpandedViewScrollListener =
            new RecyclerView.OnScrollListener() {
                @Override
                public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                    super.onScrolled(recyclerView, dx, dy);
                    if (dx != 0 || dy != 0) {
                        hideExpandedStickerPreview();
                    }
                }
            };
    private final ActivityResultLauncher<PickVisualMediaRequest> pickStickersLauncher;
    private RecyclerView recyclerView;
    private View clickedStickerPreview;
    @Getter
    private SelectionTracker<Uri> selectionTracker;
    @Getter
    private List<Uri> stickerUris;
    @Setter
    private boolean isSelectionAllowed;
    @Getter
    private int recyclerViewWidth;


    public StickerPreviewAdapter(
            @NonNull LayoutInflater layoutInflater,
            @NonNull ImageView expandedStickerView,
            @NonNull Drawable stickerSelectedBorder,
            @NonNull ActivityResultLauncher<PickVisualMediaRequest> pickStickersLauncher,
            @NonNull List<Uri> stickerUris) {
        this.layoutInflater = layoutInflater;
        this.expandedStickerPreview = expandedStickerView;
        this.stickerSelectedBorder = stickerSelectedBorder;
        this.pickStickersLauncher = pickStickersLauncher;
        this.stickerUris = stickerUris;
    }

    public static boolean isSticker(Uri uri) {
        return !PICK_STICKERS_BUTTON_IMAGE_URI.equals(uri);
    }

    @NonNull
    @Override
    public StickerPreviewViewHolder onCreateViewHolder(@NonNull final ViewGroup viewGroup, final int i) {
        View itemView = layoutInflater.inflate(R.layout.sticker_image_item, viewGroup, false);
        StickerPreviewViewHolder vh = new StickerPreviewViewHolder(itemView);

        ViewGroup.LayoutParams layoutParams = vh.stickerPreviewView.getLayoutParams();
        vh.stickerPreviewView.setLayoutParams(layoutParams);

        return vh;
    }

    @Override
    public void onBindViewHolder(@NonNull final StickerPreviewViewHolder vh, final int i) {
        ImageView stickerView = vh.stickerPreviewView;
        Uri stickerUri = stickerUris.get(i);

        stickerView.setImageURI(stickerUri);
        setStickerViewOnClickListener(stickerUri, stickerView);

        if (isSelectionAllowed && isSticker(stickerUri)) {
            handleViewSelection(stickerView, stickerUri);
        }
        setRecyclerViewWidth();
    }

    @Override
    public void onAttachedToRecyclerView(@NonNull RecyclerView recyclerView) {
        super.onAttachedToRecyclerView(recyclerView);
        this.recyclerView = recyclerView;
        recyclerView.addOnScrollListener(hideExpandedViewScrollListener);
        recyclerViewWidth = recyclerView.getWidth();
    }

    @Override
    public void onDetachedFromRecyclerView(@NonNull RecyclerView recyclerView) {
        super.onDetachedFromRecyclerView(recyclerView);
        recyclerView.removeOnScrollListener(hideExpandedViewScrollListener);
        this.recyclerView = null;
        recyclerViewWidth = 0;
    }

    @Override
    public int getItemCount() {
        return stickerUris.size();
    }

    public void setSelectionTracker(@NonNull SelectionTracker<Uri> selectionTracker, @NonNull SelectionTracker.SelectionObserver<Uri> observer) {
        this.selectionTracker = selectionTracker;
        this.selectionTracker.addObserver(observer);
    }

    public void setStickerUris(List<Uri> uris) {
        stickerUris = uris;
        notifyDataSetChanged();
    }

    public void addPickedStickers(final List<Uri> uriList) {
        if (uriList != null && !uriList.isEmpty()) {
            int currentTotalStickers = stickerUris.size();
            int numItemsInserted = uriList.size();
            stickerUris.addAll(uriList);
            notifyItemRangeInserted(currentTotalStickers, numItemsInserted);
        }
    }

    public void addPickedSticker(final Uri uri) {
        if (uri != null) {
            stickerUris.add(uri);
            notifyItemInserted(stickerUris.size() - 1);
        }
    }

    public void removeStickers(final List<Uri> uris) {
        stickerUris.removeAll(uris);
        getSelectionTracker().clearSelection();
        notifyDataSetChanged();
    }

    public Uri getUri(int position) {
        return stickerUris.get(position);
    }

    public int indexOf(Uri uri) {
        return stickerUris.indexOf(uri);
    }

    public void addUri(int index, Uri uri) {
        stickerUris.add(index, uri);
        notifyItemInserted(index);
    }

    public void removeUri(int index, Uri uri) {
        stickerUris.remove(uri);
        notifyItemRemoved(index);
    }

    private void handleClick(View view, Uri uri) {
        if (!selectionTracker.hasSelection()) {
            if (isStickerPreviewExpanded()) {
                hideExpandedStickerPreview();
                return;
            }
            showExpandedStickerPreview(view, uri);
        }
    }

    private void showExpandedStickerPreview(View view, Uri uri) {
        this.clickedStickerPreview = view;
        positionExpandedStickerPreview(uri);

        expandedStickerPreview.setVisibility(VISIBLE);
        expandedStickerPreview.setImageURI(uri);
        recyclerView.setAlpha(EXPANDED_STICKER_PREVIEW_BACKGROUND_ALPHA);

        expandedStickerPreview.setOnClickListener(v -> hideExpandedStickerPreview());

    }

    private void positionExpandedStickerPreview(Uri uri) {
        final StickerPreviewViewHolder clickedViewHolder =
                (StickerPreviewViewHolder)
                        recyclerView.findViewHolderForAdapterPosition(stickerUris.indexOf(uri));

        if (clickedViewHolder == null) {
            hideExpandedStickerPreview();
            return;
        }
        clickedStickerPreview = clickedViewHolder.itemView;

        // 1. Get the absolute coordinates of the clicked view on the screen
        final int[] clickedViewCoords = new int[2];
        clickedStickerPreview.getLocationOnScreen(clickedViewCoords);

        // 2. Get the absolute coordinates of the expanded view's PARENT on the screen
        final View parentView = (View) expandedStickerPreview.getParent();
        final int[] parentCoords = new int[2];
        parentView.getLocationOnScreen(parentCoords);

        // 3. Calculate the clicked view's center relative to the PARENT's coordinate system
        //    We do this by subtracting the parent's screen coordinates from the clicked view's.
        final float clickedViewCenterX = (clickedViewCoords[0] - parentCoords[0]) + (clickedStickerPreview.getWidth() / 2f);
        final float clickedViewCenterY = (clickedViewCoords[1] - parentCoords[1]) + (clickedStickerPreview.getHeight() / 2f);

        // 4. Check if getWidth() returns 0 and use a fallback if needed.
        //    This prevents the view from positioning incorrectly before it's measured.
        final int expandedViewWidth = expandedStickerPreview.getWidth() != 0
                ? expandedStickerPreview.getWidth()
                : (int) expandedStickerPreview.getContext().getResources().getDimension(R.dimen.expanded_sticker_preview_size);

        final int expandedViewHeight = expandedStickerPreview.getHeight() != 0
                ? expandedStickerPreview.getHeight()
                : (int) expandedStickerPreview.getContext().getResources().getDimension(R.dimen.expanded_sticker_preview_size);

        // 5. Calculate the top-left position for the expanded view to be centered
        final float expandedViewLeftX = clickedViewCenterX - (expandedViewWidth / 2f);
        final float expandedViewTopY = clickedViewCenterY - (expandedViewHeight / 2f);

        // Set the position relative to the parent view.
        expandedStickerPreview.setX(expandedViewLeftX);
        expandedStickerPreview.setY(expandedViewTopY);
    }

    private void hideExpandedStickerPreview() {
        if (isStickerPreviewExpanded()) {
            clickedStickerPreview.setVisibility(VISIBLE);
            expandedStickerPreview.setVisibility(INVISIBLE);
            recyclerView.setAlpha(STICKER_PREVIEW_MAX_ALPHA);
        }
    }

    private boolean isStickerPreviewExpanded() {
        return expandedStickerPreview.getVisibility() == VISIBLE;
    }

    private void setStickerViewOnClickListener(Uri uri, ImageView stickerView) {
        if (isSticker(uri)) {
            stickerView.setOnClickListener(v -> handleClick(v, uri));
        } else {
            stickerView.setOnClickListener(v -> pickStickersToAdd());
        }
    }

    private void handleViewSelection(ImageView stickerView, Uri uri) {
        if (selectionTracker.isSelected(uri)) {
            select(stickerView);
        } else {
            unselect(stickerView);
        }
    }

    private void select(ImageView stickerView) {
        stickerView.setActivated(true);
        stickerView.setAlpha(SELECTED_STICKER_PREVIEW_ALPHA);
        stickerView.setBackground(stickerSelectedBorder);
    }

    private void unselect(ImageView stickerView) {
        stickerView.setActivated(false);
        stickerView.setAlpha(STICKER_PREVIEW_MAX_ALPHA);
        stickerView.setBackground(null);
    }

    private void pickStickersToAdd() {
        pickStickersLauncher.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(new ActivityResultContracts.PickVisualMedia.SingleMimeType(MIME_TYPE_WEBP))
                .build());
    }

    private void setRecyclerViewWidth() {
        if (recyclerViewWidth == 0) {
            recyclerViewWidth = recyclerView.getWidth();
        }
    }

}
