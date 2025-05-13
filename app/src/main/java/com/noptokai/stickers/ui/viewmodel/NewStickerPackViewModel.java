package com.noptokai.stickers.ui.viewmodel;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.viewmodel.CreationExtras;
import androidx.lifecycle.viewmodel.ViewModelInitializer;

import com.noptokai.stickers.ui.viewmodel.uistate.StickerUiState;
import com.noptokai.stickers.ui.viewmodel.uistate.StickerPackUiState;
import com.noptokai.stickers.ui.viewmodel.uistate.TrayImageUiState;

import java.util.List;

import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.schedulers.Schedulers;
import lombok.NonNull;


public class NewStickerPackViewModel extends StickerPackViewModel {


    public static final ViewModelInitializer<NewStickerPackViewModel> INITIALIZER = new ViewModelInitializer<>(
            NewStickerPackViewModel.class,
            NewStickerPackViewModel::new);


    private final MutableLiveData<Long> insertedId;
    private final StickerPackUiState stickerPack;


    NewStickerPackViewModel(@NonNull CreationExtras creationExtras) {
        super(creationExtras);
        insertedId = new MutableLiveData<>();
        stickerPack = new StickerPackUiState();
    }

    public MutableLiveData<Long> insertedIds() {
        return insertedId;
    }

    public void setData(String packName, String publisher, TrayImageUiState trayImage, List<StickerUiState> stickers, boolean isAnimated) {
        stickerPack.setName(packName);
        stickerPack.setPublisher(publisher);
        stickerPack.setTrayImage(trayImage);
        stickerPack.addStickers(stickers);
        stickerPack.setAnimatedStickerPack(isAnimated);
    }

    public void createStickerPack() {
        getDisposables().add(
                getUseCase().createStickerPack(stickerPack)
                        .observeOn(AndroidSchedulers.mainThread())
                        .subscribeOn(Schedulers.io())
                        .doOnSuccess(insertedId::setValue)
                        .doOnError(e -> insertedId.setValue(0L))
                        .subscribe()
        );
    }

}
