package com.noptokai.stickers.usecase;

import static com.noptokai.stickers.provider.CustomStickerContentProvider.METHOD_ADD_NEW_STICKER_PACK;

import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;

import androidx.annotation.NonNull;

import com.noptokai.stickers.BuildConfig;
import com.noptokai.stickers.dao.StickerPackDao;
import com.noptokai.stickers.entity.NewStickerPack;
import com.noptokai.stickers.entity.StickerPack;
import com.noptokai.stickers.entity.StickerPackException;
import com.noptokai.stickers.ui.StickerPackListActivity;
import com.noptokai.stickers.util.Mapper;
import com.noptokai.stickers.util.Validator;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;


public class StickerPackUseCase {


    private final StickerPackDao dao;
    private final Validator validator;
    private final Mapper mapper;


    public StickerPackUseCase(@NonNull final StickerPackDao dao, @NonNull final Validator validator, @NonNull final Mapper mapper){
        this.dao = dao;
        this.validator = validator;
        this.mapper = mapper;
    }

    public Uri getImageUri(@NonNull final String identifier, @NonNull final String fileName){
        return dao.getImageUri(identifier, fileName);
    }

    public void initStorageFiles() throws StickerPackException {
        try {
            dao.initStorageFiles();
        } catch (IOException e) {
            logE("Could not initialize storage files", e);
            throw new StickerPackException(e);
        }
    }

    public List<StickerPack> getAll() throws StickerPackException {
        try {
            return dao.getAll().getStickerPackList();
        } catch (IOException e) {
            logE("Could not read sticker packs", e);
            throw new StickerPackException(e);
        }
    }

    public File fetchSticker(@NonNull String fileName, @NonNull String identifier){
        return dao.fetchSticker(fileName, identifier);
    }

    public StickerPack createStickerPack(@NonNull Context context, @NonNull NewStickerPack newStickerPack) throws StickerPackException {
        StickerPack insertedStickerPack;
        validator.validateNewStickerPack(context, newStickerPack);
        String identifier = null;
        int rollbackStepCount = 0;
        try{
            identifier = dao.nextId();
            validator.validateIdentifier(identifier);

            dao.initStickerPackDirectory(identifier);
            rollbackStepCount++;

            saveImageFiles(context, identifier, newStickerPack);
            rollbackStepCount++;

            insertedStickerPack = dao.insert(mapper.map(context, identifier, newStickerPack));
            rollbackStepCount++;

            addToContentProvider(context, insertedStickerPack);
        } catch (IOException e){
            logE("Could not create sticker pack", e);
            rollbackInsert(identifier, rollbackStepCount);
            throw new StickerPackException(e);
        }
        return insertedStickerPack;
    }

    public int deleteStickerPack(@NonNull final String identifier) throws StickerPackException {
        try{
            dao.deleteStickerPackAssets(identifier);
            return dao.delete(identifier);
        } catch (IOException e) {
            logE("Could not delete sticker pack", e);
            throw new StickerPackException(e);
        }
    }

    public byte[] getStickerBytes(@NonNull Context context, @NonNull final String identifier, @NonNull final String name) throws IOException {
        try (final InputStream inputStream = context.getContentResolver().openInputStream(getImageUri(identifier, name));
             final ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
            if (inputStream == null) {
                throw new IOException("Can not read sticker asset:" + identifier + "/" + name);
            }
            int read;
            byte[] data = new byte[16384];

            while ((read = inputStream.read(data, 0, data.length)) != -1) {
                buffer.write(data, 0, read);
            }
            return buffer.toByteArray();
        }
    }

    private void addToContentProvider(@NonNull Context context, StickerPack newStickerPack) {
        Bundle bundle = new Bundle();
        bundle.putParcelable(StickerPackListActivity.EXTRA_NEW_STICKER_PACK_DATA, newStickerPack);
        context.getContentResolver().call(
                BuildConfig.CONTENT_PROVIDER_AUTHORITY, METHOD_ADD_NEW_STICKER_PACK, null, bundle);
    }

    private void saveImageFiles(@NonNull Context context, String identifier, NewStickerPack newStickerPack) throws IOException {
        dao.saveTrayImageFile(context, newStickerPack.getTrayIconImageUri(), identifier);
        int totalStickers = newStickerPack.getStickerUris().size();
        int numStickersSaved = dao.saveStickerImageFiles(newStickerPack.getStickerUris(), identifier);
        if(numStickersSaved != totalStickers){
            logE(String.format(Locale.getDefault(),"Only %d of %d stickers have been saved", numStickersSaved, totalStickers), null);
        }
    }

    private void rollbackInsert(final String identifier, int rollbackStepCount){
        try {
            dao.rollbackInsert(identifier, rollbackStepCount);
        } catch (IOException ex) {
            throw new IllegalStateException("Sticker pack creation rollback failed");
        }
    }

    private static void logE(String msg, Throwable e){
        Log.e(StickerPackUseCase.class.getSimpleName(), msg, e);
    }
}
