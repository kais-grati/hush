package com.hush.focus.data.repo;

import androidx.lifecycle.LiveData;

import com.hush.focus.data.local.Preset;
import com.hush.focus.data.local.PresetDao;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

/**
 * Repository that loads and stores preset data.
 */
public final class PresetRepository {

    private final PresetDao dao;
    private final ExecutorService executor;
    private final LiveData<List<Preset>> presets;



    /**
     * Creates a new PresetRepository instance.
     *
     * @param dao the dao
     */
    public PresetRepository(PresetDao dao) {
        this.dao = dao;
        this.executor = RepoExecutors.singleThread();
        this.presets = dao.observeAll();
    }

    public LiveData<List<Preset>> getPresets() {
        return presets;
    }

    public LiveData<Preset> preset(long id) {
        return dao.observe(id);
    }



    /**
     * Persists the value.
     *
     * @param preset the preset
     * @return a future containing the result
     */
    public CompletableFuture<Long> save(Preset preset) {
        return CompletableFuture.supplyAsync(() -> {
            if (preset.id == 0L) {
                return dao.insert(preset);
            }
            dao.update(preset);
            return preset.id;
        }, executor);
    }

    public CompletableFuture<Void> delete(Preset preset) {
        return CompletableFuture.runAsync(() -> dao.delete(preset), executor);
    }
}
