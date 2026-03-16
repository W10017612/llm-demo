package com.example.llmdemo.config;

import org.springframework.ai.vectorstore.SimpleVectorStore;

import java.io.File;

public class VectorStorePersistence {

    private final SimpleVectorStore store;
    private final File file;

    public VectorStorePersistence(SimpleVectorStore store, File file) {
        this.store = store;
        this.file = file;
    }

    public void save() {
        file.getParentFile().mkdirs();
        store.save(file);
    }
}
