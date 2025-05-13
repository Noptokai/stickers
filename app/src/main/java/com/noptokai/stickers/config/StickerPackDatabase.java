package com.noptokai.stickers.config;

import androidx.room.Database;
import androidx.room.RoomDatabase;

import com.noptokai.stickers.dao.IStickerPackDao;
import com.noptokai.stickers.domain.entity.Sticker;
import com.noptokai.stickers.domain.entity.StickerPack;


@Database(entities = {StickerPack.class, Sticker.class}, version = 1)
public abstract class StickerPackDatabase extends RoomDatabase {


    public abstract IStickerPackDao stickerPackDao();

}
