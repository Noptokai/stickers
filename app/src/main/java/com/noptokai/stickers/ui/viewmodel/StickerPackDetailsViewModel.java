package com.noptokai.stickers.ui.viewmodel;

import static com.noptokai.stickers.domain.StickerOperation.ADD;
import static com.noptokai.stickers.domain.StickerOperation.REMOVE;
import static com.noptokai.stickers.ui.StickerPackListActivity.EXTRA_STICKER_PACK;

import android.net.Uri;
import android.os.Bundle;
import android.os.Parcel;
import android.text.TextUtils;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandleSupport;
import androidx.lifecycle.viewmodel.CreationExtras;
import androidx.lifecycle.viewmodel.ViewModelInitializer;

import com.noptokai.stickers.domain.StickerOperation;
import com.noptokai.stickers.ui.viewmodel.uistate.ImageUiState;
import com.noptokai.stickers.ui.viewmodel.uistate.StickerPackUiState;
import com.noptokai.stickers.ui.viewmodel.uistate.StickerUiState;
import com.noptokai.stickers.ui.viewmodel.uistate.TrayImageUiState;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.schedulers.Schedulers;
import lombok.Getter;
import lombok.NonNull;


public class StickerPackDetailsViewModel extends StickerPackViewModel {


    public static final ViewModelInitializer<StickerPackDetailsViewModel> INITIALIZER = new ViewModelInitializer<>(
            StickerPackDetailsViewModel.class,
            creationExtras -> new StickerPackDetailsViewModel(creationExtras, getStickerPackExtra(creationExtras))
    );

    private final MutableLiveData<Long> updatedId;
    private final MutableLiveData<Long> deletedId;
    private final MutableLiveData<Boolean> stickerPackChanges;

    @Getter
    private StickerPackUiState stickerPackUpdate;
    private boolean updatedTrayImage;
    private final Map<StickerUiState, StickerOperation> stickersChangeRegistry;


    StickerPackDetailsViewModel(@NonNull CreationExtras creationExtras, @NonNull StickerPackUiState stickerPack) {
        super(creationExtras, stickerPack);
        updatedId = new MutableLiveData<>();
        deletedId = new MutableLiveData<>();
        stickerPackChanges = new MutableLiveData<>();
        stickersChangeRegistry = new HashMap<>();
        stickerPackUpdate = cloneStickerPack(stickerPack);
    }

    private static StickerPackUiState getStickerPackExtra(@NonNull CreationExtras creationExtras) {
        Bundle stickerPackBundle = creationExtras.get(SavedStateHandleSupport.DEFAULT_ARGS_KEY);
        assert stickerPackBundle != null;
        StickerPackUiState stickerPack = stickerPackBundle.getParcelable(EXTRA_STICKER_PACK);
        assert stickerPack != null;
        return stickerPack;
    }

    public MutableLiveData<Long> updatedIds() {
        return updatedId;
    }

    public MutableLiveData<Long> deletedIds() {
        return deletedId;
    }

    public MutableLiveData<Boolean> stickerPackChanges() {
        return stickerPackChanges;
    }

    public void updateStickerPack() {
        if (!getStickerPack().equals(stickerPackUpdate)) {
            boolean stickerPackHasChanges = stickerPackHasChanges();
            applyChangesToStickerPack();
            getDisposables().add(
                    stickerPackUseCase().updateStickerPack(
                                    getStickerPack(),
                                    stickerPackHasChanges,
                                    updatedTrayImage,
                                    stickersChangeRegistry)
                            .observeOn(AndroidSchedulers.mainThread())
                            .subscribeOn(Schedulers.io())
                            .doOnComplete(() -> updatedId.setValue(Long.parseLong(getStickerPack().getIdentifier())))
                            .doOnError(e -> updatedId.setValue(0L))
                            .subscribe()
            );
        }
    }

    public void deleteStickerPack() {
        getDisposables().add(
                stickerPackUseCase().deleteStickerPack(getStickerPack())
                        .observeOn(AndroidSchedulers.mainThread())
                        .subscribeOn(Schedulers.io())
                        .doOnComplete(() -> deletedId.setValue(Long.parseLong(getStickerPack().getIdentifier())))
                        .doOnError(e -> deletedId.setValue(0L))
                        .subscribe()
        );
    }

    @Override
    public void setName(String name) {
        if (!getStickerPack().getName().equals(name)) {
            stickerPackUpdate.setName(name);
            emmitChange();
        }
    }

    @Override
    public void setPublisher(String publisher) {
        if (!getStickerPack().getPublisher().equals(publisher)) {
            stickerPackUpdate.setPublisher(publisher);
            emmitChange();
        }
    }

    @Override
    public void setTrayImage(Uri uri) {
        TrayImageUiState trayImage = toTrayImage(uri);
        if (!haveSameContent(getStickerPack().getTrayImage(), trayImage)) {
            stickerPackUpdate.setTrayImage(toTrayImage(uri));
            updatedTrayImage = true;
            emmitChange();
        }
    }

    @Override
    public List<StickerUiState> getStickers() {
        return getStickerPackUpdate().getStickers();
    }

    @Override
    public void addStickers(List<Uri> uris) {
        List<StickerUiState> stickers = toStickers(uris);
        stickerPackUpdate.addStickers(stickers);
        stickers.forEach(sticker -> stickersChangeRegistry.put(sticker, ADD));
        emmitChange();
    }

    @Override
    public void removeStickers(List<StickerUiState> stickers) {
        stickerPackUpdate.removeStickers(stickers);
        stickers.forEach(sticker -> stickersChangeRegistry.putIfAbsent(sticker, REMOVE));
        emmitChange();
    }

    @Override
    public void setIsAnimated(boolean isAnimated) {
        stickerPackUpdate.setAnimatedStickerPack(isAnimated);
        emmitChange();
    }

    public void discardUnsavedChanges() {
        stickerPackUpdate = cloneStickerPack(getStickerPack());
    }

    private boolean stickerPackHasChanges() {
        return !getStickerPack().getName().equals(getStickerPackUpdate().getName())
                || !getStickerPack().getPublisher().equals(getStickerPackUpdate().getPublisher())
                || !getStickerPack().getTrayImage().getFileName().equals(getStickerPackUpdate().getTrayImage().getFileName())
                || getStickerPack().isAnimatedStickerPack() != getStickerPackUpdate().isAnimatedStickerPack();
    }

    private boolean haveSameContent(ImageUiState one, ImageUiState other) {
        if (one == null) {
            return other == null;
        } else if (other == null) {
            return false;
        } else {
            byte[] oneContent = Optional.ofNullable(one.getContent()).orElse(getExternalImageBytes(one.getUri()));
            byte[] otherContent = Optional.ofNullable(other.getContent()).orElse(getExternalImageBytes(other.getUri()));
            return Arrays.equals(oneContent, otherContent);
        }
    }

    private StickerPackUiState cloneStickerPack(StickerPackUiState stickerPack) {
        Parcel parcel = null;
        try {
            parcel = Parcel.obtain();
            stickerPack.writeToParcel(parcel, 0);
            parcel.setDataPosition(0);
            return StickerPackUiState.CREATOR.createFromParcel(parcel);
        } finally {
            if (parcel != null) {
                parcel.recycle();
            }
        }
    }

    private void applyChangesToStickerPack() {
        if (!TextUtils.isEmpty(stickerPackUpdate.getName()) && !getStickerPack().getName().equals(stickerPackUpdate.getName())) {
            getStickerPack().setName(stickerPackUpdate.getName());
        }
        if (!TextUtils.isEmpty(stickerPackUpdate.getPublisher()) && !getStickerPack().getPublisher().equals(stickerPackUpdate.getPublisher())) {
            getStickerPack().setPublisher(stickerPackUpdate.getPublisher());
        }
        if (getStickerPack().isAnimatedStickerPack() != stickerPackUpdate.isAnimatedStickerPack()) {
            getStickerPack().setAnimatedStickerPack(stickerPackUpdate.isAnimatedStickerPack());
        }
        if (stickerPackUpdate.getTrayImage() != null && !getStickerPack().getTrayImage().equals(stickerPackUpdate.getTrayImage())) {
            getStickerPack().setTrayImage(stickerPackUpdate.getTrayImage());
        }
        if (getStickerPack().getStickers() != null && !getStickerPack().getStickers().equals(stickerPackUpdate.getStickers())) {
            getStickerPack().setStickers(stickerPackUpdate.getStickers());
        }
    }

    private void emmitChange() {
        stickerPackChanges.setValue(hasStickerPackChanged());
    }

    public boolean hasStickerPackChanged() {
        return !getStickerPack().equals(getStickerPackUpdate());
    }

}
