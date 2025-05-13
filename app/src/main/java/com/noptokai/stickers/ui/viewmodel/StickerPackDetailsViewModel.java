package com.noptokai.stickers.ui.viewmodel;

import static com.noptokai.stickers.ui.StickerPackListActivity.EXTRA_STICKER_PACK;

import android.os.Bundle;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandleSupport;
import androidx.lifecycle.viewmodel.CreationExtras;
import androidx.lifecycle.viewmodel.ViewModelInitializer;

import com.noptokai.stickers.ui.viewmodel.uistate.StickerPackUiState;

import java.io.IOException;

import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.schedulers.Schedulers;
import lombok.Getter;
import lombok.NonNull;


public class StickerPackDetailsViewModel extends StickerPackViewModel {


    public static final ViewModelInitializer<StickerPackDetailsViewModel> INITIALIZER = new ViewModelInitializer<>(
            StickerPackDetailsViewModel.class,
            creationExtras -> new StickerPackDetailsViewModel(creationExtras, getStickerPackExtra(creationExtras))
    );


    private final MutableLiveData<Long> deletedId;
    @Getter
    private final StickerPackUiState stickerPack;


    StickerPackDetailsViewModel(@NonNull CreationExtras creationExtras, @NonNull StickerPackUiState stickerPack) {
        super(creationExtras);
        deletedId = new MutableLiveData<>();
        this.stickerPack = stickerPack;
    }

    private static StickerPackUiState getStickerPackExtra(@NonNull CreationExtras creationExtras) {
        Bundle stickerPackBundle = creationExtras.get(SavedStateHandleSupport.DEFAULT_ARGS_KEY);
        assert stickerPackBundle != null;
        StickerPackUiState stickerPack = stickerPackBundle.getParcelable(EXTRA_STICKER_PACK);
        assert stickerPack != null;
        return stickerPack;
    }

    public MutableLiveData<Long> deletedIds() {
        return deletedId;
    }

    public void deleteStickerPack() throws IOException {
        getDisposables().add(
                getUseCase().deleteStickerPack(stickerPack)
                        .observeOn(AndroidSchedulers.mainThread())
                        .subscribeOn(Schedulers.io())
                        .doOnComplete(() -> deletedId.setValue(Long.parseLong(stickerPack.getIdentifier())))
                        .doOnError(e -> deletedId.setValue(0L))
                        .subscribe()
        );
    }

}
