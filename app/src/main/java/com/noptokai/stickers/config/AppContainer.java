package com.noptokai.stickers.config;

import android.content.Context;

import androidx.annotation.NonNull;

import com.noptokai.stickers.dao.StickerPackDao;
import com.noptokai.stickers.usecase.StickerPackUseCase;
import com.noptokai.stickers.util.Mapper;
import com.noptokai.stickers.util.Validator;


public class AppContainer {


    private final StickerPackUseCase useCase;


    public AppContainer(@NonNull Context context) {
        useCase = new StickerPackUseCase(new StickerPackDao(context), new Validator(), new Mapper());
    }

    public StickerPackUseCase useCase() {
        return useCase;
    }

}
