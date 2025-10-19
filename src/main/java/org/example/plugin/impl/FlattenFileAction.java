package org.example.plugin.impl;

import org.example.plugin.ActionLogger;
import org.example.plugin.FileAction;

import java.io.File;

/**
 * Plugin that flattens directory structures.
 * TODO: Implement the flatten logic
 */
public class FlattenFileAction implements FileAction {

    @Override
    public String getActionName() {
        return "Flatten Directory";
    }

    @Override
    public void execute(File file, ActionLogger logger) throws Exception {
        // TODO: Implement flatten logic
        logger.info("Processing: " + file.getName());
        logger.info("Flatten functionality not yet implemented");
    }

    @Override
    public String getDescription() {
        return "Flattens directory structures by moving all nested files to a single level";
    }
}
