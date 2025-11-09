package com.noptokai.stickers.ui.viewmodel;

import static com.noptokai.stickers.domain.StickerOperation.ADD;
import static com.noptokai.stickers.domain.StickerOperation.REMOVE;

import android.net.Uri;
import android.os.Bundle;
import android.os.Parcel;
import android.util.Log;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandleSupport;
import androidx.lifecycle.viewmodel.CreationExtras;
import androidx.lifecycle.viewmodel.ViewModelInitializer;

import com.noptokai.stickers.domain.StickerOperation;
import com.noptokai.stickers.ui.viewmodel.uistate.ImageUiState;
import com.noptokai.stickers.ui.viewmodel.uistate.StickerPackUiState;
import com.noptokai.stickers.ui.viewmodel.uistate.StickerUiState;
import com.noptokai.stickers.ui.viewmodel.uistate.TrayImageUiState;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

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
            getDisposables().add(
                    stickerPackUseCase().updateStickerPack(
                                    stickerPackUpdate,
                                    stickerPackHasChanges,
                                    updatedTrayImage,
                                    stickersChangeRegistry)
                            .observeOn(AndroidSchedulers.mainThread())
                            .subscribeOn(Schedulers.io())
                            .doOnSuccess(stickerPackUiState -> updatedId.setValue(Long.parseLong(stickerPackUiState.getIdentifier())))
                            .doOnError(e -> {
                                updatedId.setValue(0L);
                                Log.d(getClass().getSimpleName(), "Error updating sticker pack", e);
                            })
                            .doAfterSuccess(this::applyChangesToStickerPack)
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
    public void setTrayImage(TrayImageUiState trayImage) {
        if (!haveSameContent(getStickerPack().getTrayImage(), trayImage)) {
            stickerPackUpdate.setTrayImage(trayImage);
            updatedTrayImage = true;
            emmitChange();
        }
    }

    @Override
    public List<StickerUiState> getStickers() {
        return stickerPackUpdate.getStickers();
    }

    @Override
    public List<Uri> getStickerUris() {
        return stickerPackUpdate.getStickers().stream().map(StickerUiState::getUri).collect(Collectors.toList());
    }

    @Override
    public void addSticker(StickerUiState sticker) {
        stickerPackUpdate.addSticker(sticker);
        stickersChangeRegistry.put(sticker, ADD);
        emmitChange();
    }

    @Override
    public void removeStickers(List<StickerUiState> stickers) {
        List<StickerUiState> tempStickersToRemove = new ArrayList<>();
        stickers.forEach(sticker -> {
            if (sticker.isTemp()) {
                stickersChangeRegistry.remove(sticker);
                tempStickersToRemove.add(sticker);
            } else {
                stickersChangeRegistry.putIfAbsent(sticker, REMOVE);
            }
        });
        removeTempStickers(tempStickersToRemove);
        stickerPackUpdate.removeStickers(stickers);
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
            byte[] oneContent = Optional.ofNullable(one.getContent()).orElse(new byte[]{});
            byte[] otherContent = Optional.ofNullable(other.getContent()).orElse(new byte[]{});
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

    private void applyChangesToStickerPack(StickerPackUiState updatedStickerPack) {
        getStickerPack().setName(updatedStickerPack.getName());
        getStickerPack().setPublisher(updatedStickerPack.getPublisher());
        getStickerPack().setAnimatedStickerPack(updatedStickerPack.isAnimatedStickerPack());
        updatedStickerPack.getTrayImage().setContent(stickerPackUpdate.getTrayImage().getContent());
        getStickerPack().setTrayImage(updatedStickerPack.getTrayImage());
        updatedStickerPack.getStickers().forEach(updatedSticker -> {
            stickerPackUpdate.getStickers().stream()
                    .filter(sticker -> sticker.getUri().equals(updatedSticker.getUri()))
                    .findFirst()
                    .ifPresent(matchedSticker -> updatedSticker.setContent(matchedSticker.getContent()));
        });
        getStickerPack().setStickers(updatedStickerPack.getStickers());
        stickerPackUpdate = cloneStickerPack(getStickerPack());
    }

    private void emmitChange() {
        stickerPackChanges.setValue(hasStickerPackChanged());
    }

    public boolean hasStickerPackChanged() {
        return !getStickerPack().equals(getStickerPackUpdate());
    }

}
