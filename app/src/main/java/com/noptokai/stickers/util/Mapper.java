package com.noptokai.stickers.util;

import static android.content.ContentResolver.SCHEME_ANDROID_RESOURCE;
import static com.noptokai.stickers.util.Constants.DEFAULT_TRAY_IMAGE_FILENAME;

import android.content.Context;
import android.net.Uri;

import androidx.annotation.NonNull;

import com.noptokai.stickers.entity.NewStickerPack;
import com.noptokai.stickers.entity.Sticker;
import com.noptokai.stickers.entity.StickerPack;

import java.util.List;
import java.util.stream.Collectors;


public class Mapper {


    public Mapper() {
    }

    public StickerPack map(@NonNull Context context, @NonNull final String identifier, @NonNull NewStickerPack newStickerPack) {
        return new StickerPack(identifier,
                newStickerPack.getName(),
                newStickerPack.getPublisher(),
                mapTrayImageUri(context, newStickerPack.getTrayIconImageUri()),
                mapUrisToFilenames(context, newStickerPack.getStickerUris()),
                newStickerPack.isAnimatedStickerPack());
    }

    private List<Sticker> mapUrisToFilenames(@NonNull Context context, @NonNull List<Uri> uris) {
        return uris.stream().map(uri -> new Sticker(Util.getFileName(context.getContentResolver(), uri))).collect(Collectors.toList());
    }

    private String mapTrayImageUri(@NonNull Context context, @NonNull Uri uri) {
        return SCHEME_ANDROID_RESOURCE.equals(uri.getScheme())
                ? DEFAULT_TRAY_IMAGE_FILENAME
                : Util.getFileName(context.getContentResolver(), uri);
    }
}
