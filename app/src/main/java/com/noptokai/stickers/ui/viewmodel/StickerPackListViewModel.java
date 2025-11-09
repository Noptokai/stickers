package com.noptokai.stickers.ui.viewmodel;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.viewmodel.CreationExtras;
import androidx.lifecycle.viewmodel.ViewModelInitializer;

import com.noptokai.stickers.ui.viewmodel.uistate.StickerPackUiState;

import java.util.List;

import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.schedulers.Schedulers;
import lombok.NonNull;


public class StickerPackListViewModel extends BaseViewModel {


    public static final String EXTRA_STICKER_PACK_LIST = "sticker_pack_list";

    public static final ViewModelInitializer<StickerPackListViewModel> INITIALIZER = new ViewModelInitializer<>(
            StickerPackListViewModel.class,
            StickerPackListViewModel::new);


    private final MutableLiveData<List<StickerPackUiState>> stickerPacks;


    StickerPackListViewModel(@NonNull CreationExtras creationExtras) {
        super(creationExtras);
        stickerPacks = new MutableLiveData<>();
    }

    public MutableLiveData<List<StickerPackUiState>> getStickerPacks() {
        if (!stickerPacks.isInitialized()) {
            getDisposables().add(stickerPackUseCase().getAll()
                    .observeOn(AndroidSchedulers.mainThread())
                    .subscribeOn(Schedulers.io())
                    .doOnError(e -> stickerPacks.setValue(List.of(new StickerPackUiState(e))))
                    .doOnNext(stickerPacks::setValue)
                    .subscribe());
        }
        return stickerPacks;
    }

}
