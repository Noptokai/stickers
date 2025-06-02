package com.noptokai.stickers.ui.recyclerview.selection;

import android.net.Uri;

import androidx.recyclerview.selection.ItemKeyProvider;
import androidx.recyclerview.widget.RecyclerView;

import com.noptokai.stickers.ui.recyclerview.StickerPreviewAdapter;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;


public class UriKeyProvider extends ItemKeyProvider<Uri> {


    private final StickerPreviewAdapter adapter;


    public UriKeyProvider(RecyclerView recyclerView) {
        super(SCOPE_CACHED);
        adapter = (StickerPreviewAdapter) recyclerView.getAdapter();
    }


    @Override
    public @Nullable Uri getKey(int position) {
        return adapter.getUri(position);
    }

    @Override
    public int getPosition(@NonNull Uri key) {
        return adapter.indexOf(key);
    }

}
