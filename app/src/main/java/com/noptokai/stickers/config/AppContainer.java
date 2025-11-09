package com.noptokai.stickers.config;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Room;

import com.noptokai.stickers.usecase.FileStorageUseCase;
import com.noptokai.stickers.usecase.IFileStorageUseCase;
import com.noptokai.stickers.usecase.StickerPackUseCase;
import com.noptokai.stickers.util.Mapper;
import com.noptokai.stickers.util.StickerPackValidator;


public class AppContainer {


    private static final String DB_NAME = "db-sticker-packs";

    private final IFileStorageUseCase fileStorageUseCase;
    private final StickerPackUseCase stickerPackUseCase;


    public AppContainer(@NonNull Context context) {
        StickerPackDatabase db = Room.databaseBuilder(context, StickerPackDatabase.class, DB_NAME).build();
        fileStorageUseCase = new FileStorageUseCase(context);
        stickerPackUseCase = new StickerPackUseCase(fileStorageUseCase, db.stickerPackDao(), new StickerPackValidator(), new Mapper());
    }

    public StickerPackUseCase stickerPackUseCase() {
        return stickerPackUseCase;
    }

    public IFileStorageUseCase fileStorageUseCase() {
        return fileStorageUseCase;
    }


}
