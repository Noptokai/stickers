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

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.recyclerview.selection.SelectionTracker;
import androidx.recyclerview.widget.RecyclerView;

import com.facebook.drawee.backends.pipeline.Fresco;
import com.facebook.drawee.interfaces.DraweeController;
import com.facebook.drawee.view.SimpleDraweeView;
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
    private final SimpleDraweeView expandedStickerPreview;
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
            @NonNull SimpleDraweeView expandedStickerView,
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
        SimpleDraweeView stickerView = vh.stickerPreviewView;
        stickerView.setImageResource(R.drawable.sticker_error);
        Uri stickerUri = stickerUris.get(i);

        stickerView.setImageURI(stickerUri);
        setStickerViewOnClickListener(i, stickerUri, stickerView);

        if (isSelectionAllowed && isSticker(stickerUri)) {
            handleViewSelection(i, stickerView);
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

    private void handleClick(View view, int position) {
        if (!selectionTracker.hasSelection()) {
            if (isStickerPreviewExpanded()) {
                hideExpandedStickerPreview();
                return;
            }
            showExpandedStickerPreview(view, position);
        }
    }

    private void showExpandedStickerPreview(View view, int position) {
        this.clickedStickerPreview = view;
        positionExpandedStickerPreview(position);

        final Uri stickerAssetUri = stickerUris.get(position);
        DraweeController controller = Fresco.newDraweeControllerBuilder()
                .setUri(stickerAssetUri)
                .setAutoPlayAnimations(true)
                .build();
        expandedStickerPreview.setImageResource(R.drawable.sticker_error);
        expandedStickerPreview.setController(controller);

        expandedStickerPreview.setVisibility(VISIBLE);
        recyclerView.setAlpha(EXPANDED_STICKER_PREVIEW_BACKGROUND_ALPHA);

        expandedStickerPreview.setOnClickListener(v -> hideExpandedStickerPreview());
    }

    private void positionExpandedStickerPreview(int selectedPosition) {
        // Calculate the view's center (x, y), then use expandedStickerPreview's height and
        // width to figure out what where to position it.
        final ViewGroup.MarginLayoutParams recyclerViewLayoutParams =
                ((ViewGroup.MarginLayoutParams) recyclerView.getLayoutParams());
        final int recyclerViewLeftMargin = recyclerViewLayoutParams.leftMargin;
        final int recyclerViewRightMargin = recyclerViewLayoutParams.rightMargin;
        final int recyclerViewWidth = recyclerView.getWidth();
        final int recyclerViewHeight = recyclerView.getHeight();

        final StickerPreviewViewHolder clickedViewHolder =
                (StickerPreviewViewHolder)
                        recyclerView.findViewHolderForAdapterPosition(selectedPosition);
        if (clickedViewHolder == null) {
            hideExpandedStickerPreview();
            return;
        }
        clickedStickerPreview = clickedViewHolder.itemView;
        final float clickedViewCenterX =
                clickedStickerPreview.getX()
                        + recyclerViewLeftMargin
                        + clickedStickerPreview.getWidth() / 2f;
        final float clickedViewCenterY =
                clickedStickerPreview.getY() + clickedStickerPreview.getHeight() / 2f;

        float expandedViewLeftX = clickedViewCenterX - expandedStickerPreview.getWidth() / 2f;
        float expandedViewTopY = clickedViewCenterY - expandedStickerPreview.getHeight() / 2f;

        // If the new x or y positions are negative, anchor them to 0 to avoid clipping
        // the left side of the device and the top of the recycler view.
        expandedViewLeftX = Math.max(expandedViewLeftX, 0);
        expandedViewTopY = Math.max(expandedViewTopY, 0);

        // If the bottom or right sides are clipped, we need to move the top left positions
        // so that those sides are no longer clipped.
        final float adjustmentX =
                Math.max(
                        expandedViewLeftX
                                + expandedStickerPreview.getWidth()
                                - recyclerViewWidth
                                - recyclerViewRightMargin,
                        0);
        final float adjustmentY =
                Math.max(expandedViewTopY + expandedStickerPreview.getHeight() - recyclerViewHeight, 0);

        expandedViewLeftX -= adjustmentX;
        expandedViewTopY -= adjustmentY;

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

    private void setStickerViewOnClickListener(int i, Uri stickerUri, SimpleDraweeView stickerView) {
        if (isSticker(stickerUri)) {
            stickerView.setOnClickListener(v -> handleClick(v, i));
        } else {
            stickerView.setOnClickListener(v -> pickStickersToAdd());
        }
    }

    private void handleViewSelection(int i, SimpleDraweeView stickerView) {
        if (selectionTracker.isSelected(stickerUris.get(i))) {
            select(stickerView);
        } else {
            unselect(stickerView);
        }
    }

    private void select(SimpleDraweeView stickerView) {
        stickerView.setActivated(true);
        stickerView.setAlpha(SELECTED_STICKER_PREVIEW_ALPHA);
        stickerView.setBackground(stickerSelectedBorder);
    }

    private void unselect(SimpleDraweeView stickerView) {
        stickerView.setActivated(false);
        stickerView.setAlpha(STICKER_PREVIEW_MAX_ALPHA);
        stickerView.setBackground(null);
    }

    private void pickStickersToAdd() {
        pickStickersLauncher.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(new ActivityResultContracts.PickVisualMedia.SingleMimeType(MIME_TYPE_WEBP))
                .build());
    }

    public void addPickedStickers(final List<Uri> uriList) {
        if (uriList != null && !uriList.isEmpty()) {
            int currentTotalStickers = stickerUris.size();
            int numItemsInserted = uriList.size();
            stickerUris.addAll(uriList);
            notifyItemRangeInserted(currentTotalStickers, numItemsInserted);
        }
    }

    private void setRecyclerViewWidth() {
        if (recyclerViewWidth == 0) {
            recyclerViewWidth = recyclerView.getWidth();
        }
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

    public void removeUris(List<Uri> uris) {
        stickerUris.removeAll(uris);
        getSelectionTracker().clearSelection();
        notifyDataSetChanged();
    }
}
