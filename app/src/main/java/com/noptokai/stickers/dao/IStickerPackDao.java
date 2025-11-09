package com.noptokai.stickers.dao;


import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Transaction;
import androidx.room.Update;

import com.noptokai.stickers.domain.entity.Sticker;
import com.noptokai.stickers.domain.entity.StickerPack;
import com.noptokai.stickers.domain.entity.StickerPackWithStickers;

import java.util.List;

import io.reactivex.Completable;
import io.reactivex.Flowable;
import io.reactivex.Single;


@Dao
public interface IStickerPackDao {


    @Transaction
    @Query("SELECT * FROM stickerpack")
    Flowable<List<StickerPackWithStickers>> getAll();

    @Transaction
    @Query("SELECT * FROM stickerpack WHERE id = :stickerPackId")
    Single<StickerPackWithStickers> getStickerPackById(long stickerPackId);

    @Insert
    Single<Long> insert(StickerPack stickerPack);

    @Insert
    Completable insertStickers(List<Sticker> stickers);

    @Update
    Completable updateStickerPack(StickerPack stickerPack);

    @Delete
    Completable deleteStickers(List<Sticker> stickers);

    @Delete
    Completable deleteStickerPackAndStickers(StickerPack stickerPack, List<Sticker> stickers);

}
