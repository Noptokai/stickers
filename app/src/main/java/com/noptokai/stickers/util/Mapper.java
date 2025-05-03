package com.noptokai.stickers.util;

import static com.noptokai.stickers.dao.StickerPackDao.DEFAULT_TRAY_IMAGE_FILENAME;
import static com.noptokai.stickers.dao.StickerPackDao.RESOURCES_URI_SCHEME;

import android.content.Context;
import android.net.Uri;

import androidx.annotation.NonNull;

import com.noptokai.stickers.entity.NewStickerPack;
import com.noptokai.stickers.entity.Sticker;
import com.noptokai.stickers.entity.StickerPack;

import java.util.List;
import java.util.stream.Collectors;


public class Mapper {


    public Mapper(){}

    public StickerPack map(@NonNull Context context, @NonNull final String identifier, @NonNull final NewStickerPack newStickerPack){
        return new StickerPack(identifier,
                newStickerPack.getPublisher(),
                newStickerPack.getPublisher(),
                mapTrayImageUri(context, newStickerPack.getTrayIconImageUri()),
                newStickerPack.isAnimatedStickerPack(),
                mapUrisToFilenames(context, newStickerPack.getStickerUris()));
    }

    private List<Sticker> mapUrisToFilenames(final Context context, final List<Uri> uris){
        return uris.stream().map(uri -> new Sticker(Util.getFileName(context.getContentResolver(), uri))).collect(Collectors.toList());
    }

    private String mapTrayImageUri(final Context context, final Uri uri){
        return RESOURCES_URI_SCHEME.equals(uri.getScheme())
                ? DEFAULT_TRAY_IMAGE_FILENAME
                : Util.getFileName(context.getContentResolver(), uri);
    }
}
