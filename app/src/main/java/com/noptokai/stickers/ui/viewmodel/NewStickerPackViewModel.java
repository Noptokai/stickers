package com.noptokai.stickers.ui.viewmodel;

import android.net.Uri;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.viewmodel.CreationExtras;
import androidx.lifecycle.viewmodel.ViewModelInitializer;

import com.noptokai.stickers.ui.viewmodel.uistate.StickerPackUiState;
import com.noptokai.stickers.ui.viewmodel.uistate.StickerUiState;
import com.noptokai.stickers.ui.viewmodel.uistate.TrayImageUiState;

import java.util.List;
import java.util.stream.Collectors;

import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.schedulers.Schedulers;
import lombok.NonNull;


public class NewStickerPackViewModel extends StickerPackViewModel {


    public static final ViewModelInitializer<NewStickerPackViewModel> INITIALIZER =
            new ViewModelInitializer<>(NewStickerPackViewModel.class, NewStickerPackViewModel::new);

    private final MutableLiveData<Long> insertedId;


    NewStickerPackViewModel(@NonNull CreationExtras creationExtras) {
        super(creationExtras, new StickerPackUiState());
        insertedId = new MutableLiveData<>();
    }

    public MutableLiveData<Long> insertedIds() {
        return insertedId;
    }

    public void setData(String packName, String publisher, boolean isAnimated) {
        StickerPackUiState stickerPack = getStickerPack();
        stickerPack.setName(packName);
        stickerPack.setPublisher(publisher);
        stickerPack.setAnimatedStickerPack(isAnimated);
    }

    public void createStickerPack() {
        getDisposables().add(
                stickerPackUseCase().createStickerPack(getStickerPack())
                        .observeOn(AndroidSchedulers.mainThread())
                        .subscribeOn(Schedulers.io())
                        .doOnSuccess(insertedId::setValue)
                        .doOnError(e -> insertedId.setValue(0L))
                        .subscribe()
        );
    }

    @Override
    public void setName(String name) {
        getStickerPack().setName(name);
    }

    public void setPublisher(String publisher) {
        getStickerPack().setPublisher(publisher);
    }

    @Override
    public void setTrayImage(TrayImageUiState trayImage) {
        getStickerPack().setTrayImage(trayImage);
    }

    @Override
    public List<StickerUiState> getStickers() {
        return getStickerPack().getStickers();
    }

    @Override
    public List<Uri> getStickerUris() {
        return getStickerPack().getStickers().stream().map(StickerUiState::getUri).collect(Collectors.toList());
    }

    @Override
    public void addSticker(StickerUiState sticker) {
        getStickerPack().addSticker(sticker);
    }

    @Override
    public void removeStickers(List<StickerUiState> stickers) {
        getStickerPack().removeStickers(stickers);
    }

    @Override
    public void setIsAnimated(boolean isAnimated) {
        getStickerPack().setAnimatedStickerPack(isAnimated);
    }

    @Override
    public boolean hasStickerPackChanged() {
        throw new UnsupportedOperationException();
    }
}
