package com.noptokai.stickers.ui.recyclerview.selection;

import android.net.Uri;

import androidx.recyclerview.selection.ItemDetailsLookup;

import org.jspecify.annotations.Nullable;


public class StickerItemDetails extends ItemDetailsLookup.ItemDetails<Uri> {


    private final Uri key;
    private final int position;


    public StickerItemDetails(Uri key, int position) {
        this.key = key;
        this.position = position;
    }

    @Override
    public int getPosition() {
        return position;
    }

    @Override
    public @Nullable Uri getSelectionKey() {
        return key;
    }

}
