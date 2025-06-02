package com.noptokai.stickers.ui.recyclerview.selection;

import static com.noptokai.stickers.ui.recyclerview.StickerPreviewAdapter.isSticker;

import android.net.Uri;
import android.view.MotionEvent;
import android.view.View;

import androidx.recyclerview.selection.ItemDetailsLookup;
import androidx.recyclerview.widget.RecyclerView;

import com.noptokai.stickers.ui.recyclerview.StickerPreviewAdapter;
import com.noptokai.stickers.ui.recyclerview.StickerPreviewViewHolder;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

public class StickerItemDetailsLookup extends ItemDetailsLookup<Uri> {


    private final RecyclerView recyclerView;


    public StickerItemDetailsLookup(RecyclerView recyclerView) {
        this.recyclerView = recyclerView;
    }

    @Override
    public @Nullable StickerItemDetails getItemDetails(@NonNull MotionEvent e) {
        View clickedSticker = recyclerView.findChildViewUnder(e.getX(), e.getY());
        if (clickedSticker != null) {
            StickerPreviewAdapter adapter = (StickerPreviewAdapter) recyclerView.getAdapter();
            assert adapter != null;
            StickerPreviewViewHolder viewHolder = (StickerPreviewViewHolder) recyclerView.getChildViewHolder(clickedSticker);
            int position = viewHolder.getAbsoluteAdapterPosition();
            Uri uri = adapter.getUri(position);
            if (isSticker(uri)) {
                return new StickerItemDetails(uri, position);
            }
        }
        return null;
    }

}
