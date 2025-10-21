package com.selectrix.plugin.impl;

import com.selectrix.plugin.ActionLogger;
import com.selectrix.plugin.FileAction;
import com.selectrix.plugin.ProcessingContext;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Plugin that flattens directory structures.
 * When executed on a directory, creates a "flatten" directory in the parent
 * and copies all contents there to avoid naming conflicts.
 */
public class FlattenFileAction implements FileAction {

    @Override
    public String getActionName() {
        return "Flatten Directory";
    }

    @Override
    public String getDescription() {
        return "Flattens directory structures by copying all contents to a 'flatten' directory";
    }

    @Override
    public void execute(File file, ProcessingContext context, ActionLogger logger) throws Exception {
        logger.info("Processing: " + file.getName());

        // Check if the entry is a directory
        if (!file.isDirectory()) {
            logger.info("Skipping: " + file.getName() + " is not a directory");
            return;
        }

        // Get the parent directory
        File parentDir = file.getParentFile();
        if (parentDir == null) {
            logger.error("Cannot flatten root directory: " + file.getAbsolutePath());
            return;
        }

        // Create flatten directory in parent
        File flattenDir = new File(parentDir, "flatten");
        if (!flattenDir.exists()) {
            if (!flattenDir.mkdir()) {
                logger.error("Failed to create flatten directory: " + flattenDir.getAbsolutePath());
                return;
            }
            logger.info("Created flatten directory: " + flattenDir.getAbsolutePath());
        } else {
            logger.info("Using existing flatten directory: " + flattenDir.getAbsolutePath());
        }

        logger.info("Flattening directory: " + file.getName());
        logger.info("Copying contents to: " + flattenDir.getAbsolutePath());

        // Get all contents of the directory
        File[] contents = file.listFiles();
        if (contents == null || contents.length == 0) {
            logger.info("Directory is empty, nothing to copy");
            return;
        }

        // Copy each item to flatten directory
        int copiedCount = 0;
        int errorCount = 0;

        for (File item : contents) {
            try {
                Path sourcePath = item.toPath();
                Path targetPath = flattenDir.toPath().resolve(item.getName());

                // Check if target already exists
                if (Files.exists(targetPath)) {
                    logger.info("Target already exists in flatten directory, skipping: " + item.getName());
                    errorCount++;
                    continue;
                }

                // Copy the item (file or directory)
                if (item.isDirectory()) {
                    copyDirectory(sourcePath, targetPath, logger);
                } else {
                    Files.copy(sourcePath, targetPath, StandardCopyOption.COPY_ATTRIBUTES);
                }
                logger.info("Copied: " + item.getName());
                copiedCount++;

            } catch (IOException e) {
                logger.error("Failed to copy " + item.getName() + ": " + e.getMessage());
                errorCount++;
            }
        }

        logger.info("Flatten complete. Copied: " + copiedCount + " items to flatten directory. Errors: " + errorCount);
    }

    /**
     * Recursively copies a directory and all its contents.
     */
    private void copyDirectory(Path source, Path target, ActionLogger logger) throws IOException {
        Files.walk(source).forEach(sourcePath -> {
            try {
                Path targetPath = target.resolve(source.relativize(sourcePath));
                if (Files.isDirectory(sourcePath)) {
                    Files.createDirectories(targetPath);
                } else {
                    Files.copy(sourcePath, targetPath, StandardCopyOption.COPY_ATTRIBUTES);
                }
            } catch (IOException e) {
                logger.error("Failed to copy " + sourcePath + ": " + e.getMessage());
            }
        });
    }
}
