package org.example.plugin.impl

import org.example.plugin.ActionLogger
import spock.lang.Specification
import spock.lang.TempDir

import java.nio.file.Files
import java.nio.file.Path

/**
 * Test specification for {@link FlattenFileAction}.
 *
 * <p>Tests verify that the flatten action correctly copies directory contents one level up
 * to the parent directory, while preserving the original directory structure.</p>
 */
class FlattenFileActionSpec extends Specification {

    @TempDir
    Path tempDir

    FlattenFileAction action
    TestActionLogger logger

    def setup() {
        action = new FlattenFileAction()
        logger = new TestActionLogger()
    }

    /**
     * Verifies that non-directory files are skipped.
     *
     * <pre>
     * Initial structure:
     * parent/
     * └── test.txt
     *
     * After flatten on test.txt:
     * parent/
     * └── test.txt (unchanged, action skipped)
     * </pre>
     */
    def "should skip non-directory files"() {
        given: "a regular file"
        File testFile = tempDir.resolve("test.txt").toFile()
        testFile.text = "content"

        when: "execute is called on the file"
        action.execute(testFile, logger)

        then: "the action logs that it's skipping the file"
        logger.infoMessages.any { it.contains("is not a directory") }
        and: "the file still exists"
        testFile.exists()
    }

    /**
     * Tests the core flatten functionality: copying files from a subdirectory to its parent.
     *
     * <pre>
     * Initial structure:
     * parent/
     * └── subdir/
     *     ├── file1.txt
     *     └── file2.txt
     *
     * After flatten on subdir:
     * parent/
     * ├── file1.txt       (copied from subdir)
     * ├── file2.txt       (copied from subdir)
     * └── subdir/         (original preserved)
     *     ├── file1.txt
     *     └── file2.txt
     * </pre>
     */
    def "should copy directory contents one level up"() {
        given: "a parent directory with a subdirectory containing files"
        File parentDir = tempDir.toFile()
        File subDir = new File(parentDir, "subdir")
        subDir.mkdir()

        File file1 = new File(subDir, "file1.txt")
        file1.text = "content1"

        File file2 = new File(subDir, "file2.txt")
        file2.text = "content2"

        when: "execute is called on the subdirectory"
        action.execute(subDir, logger)

        then: "files are copied to parent directory"
        new File(parentDir, "file1.txt").exists()
        new File(parentDir, "file2.txt").exists()

        and: "original files still exist in subdirectory"
        file1.exists()
        file2.exists()

        and: "subdirectory still exists"
        subDir.exists()

        and: "copied files have same content"
        new File(parentDir, "file1.txt").text == "content1"
        new File(parentDir, "file2.txt").text == "content2"

        and: "success is logged"
        logger.infoMessages.any { it.contains("Copied: file1.txt") }
        logger.infoMessages.any { it.contains("Copied: file2.txt") }
        logger.infoMessages.any { it.contains("Flatten complete. Copied: 2") }
    }

    /**
     * Verifies that nested subdirectories are recursively copied with their complete structure.
     *
     * <p>This test ensures that when a directory contains other directories, those subdirectories
     * are copied as complete directory trees, not just as empty folders.</p>
     *
     * <pre>
     * Initial structure:
     * parent/
     * └── subdir/              ← Flatten this
     *     └── nested/          ← Subdirectory inside subdir
     *         └── nested.txt
     *
     * After flatten on subdir:
     * parent/
     * ├── nested/              ← Copied from subdir (entire directory tree)
     * │   └── nested.txt       ← File inside copied directory
     * └── subdir/              ← Original preserved
     *     └── nested/
     *         └── nested.txt
     * </pre>
     */
    def "should handle nested directories"() {
        given: "a directory structure with nested subdirectories"
        File parentDir = tempDir.toFile()
        File subDir = new File(parentDir, "subdir")
        subDir.mkdir()

        File nestedDir = new File(subDir, "nested")
        nestedDir.mkdir()

        File nestedFile = new File(nestedDir, "nested.txt")
        nestedFile.text = "nested content"

        when: "execute is called on the subdirectory"
        action.execute(subDir, logger)

        then: "nested directory is copied to parent with full structure"
        File copiedNestedDir = new File(parentDir, "nested")
        copiedNestedDir.exists()
        copiedNestedDir.isDirectory()

        and: "nested file exists in copied structure"
        new File(copiedNestedDir, "nested.txt").exists()
        new File(copiedNestedDir, "nested.txt").text == "nested content"

        and: "original nested structure still exists"
        nestedDir.exists()
        nestedFile.exists()
    }

    /**
     * Tests collision handling when a file with the same name already exists in the target.
     *
     * <p>The flatten action should not overwrite existing files. Instead, it skips them
     * and logs a message.</p>
     *
     * <pre>
     * Initial structure:
     * parent/
     * ├── duplicate.txt      (content: "parent content")
     * └── subdir/
     *     └── duplicate.txt  (content: "subdir content")
     *
     * After flatten on subdir:
     * parent/
     * ├── duplicate.txt      (unchanged: "parent content" - not overwritten)
     * └── subdir/
     *     └── duplicate.txt  (unchanged: "subdir content")
     * </pre>
     */
    def "should skip files that already exist in target location"() {
        given: "a subdirectory with a file and a file with same name in parent"
        File parentDir = tempDir.toFile()
        File subDir = new File(parentDir, "subdir")
        subDir.mkdir()

        File fileInSub = new File(subDir, "duplicate.txt")
        fileInSub.text = "subdir content"

        File fileInParent = new File(parentDir, "duplicate.txt")
        fileInParent.text = "parent content"

        when: "execute is called on the subdirectory"
        action.execute(subDir, logger)

        then: "the existing file is not overwritten"
        fileInParent.text == "parent content"

        and: "an info message is logged about skipping"
        logger.infoMessages.any { it.contains("Target already exists, skipping: duplicate.txt") }

        and: "error count is incremented"
        logger.infoMessages.any { it.contains("Errors: 1") }
    }

    /**
     * Tests handling of empty directories.
     *
     * <p>Empty directories should be handled gracefully with no copy operations.</p>
     *
     * <pre>
     * Initial structure:
     * parent/
     * └── empty/  (empty directory)
     *
     * After flatten on empty:
     * parent/
     * └── empty/  (unchanged, nothing to copy)
     * </pre>
     */
    def "should handle empty directories"() {
        given: "an empty subdirectory"
        File parentDir = tempDir.toFile()
        File emptyDir = new File(parentDir, "empty")
        emptyDir.mkdir()

        when: "execute is called on the empty directory"
        action.execute(emptyDir, logger)

        then: "a message is logged about empty directory"
        logger.infoMessages.any { it.contains("Directory is empty, nothing to copy") }

        and: "the empty directory still exists"
        emptyDir.exists()
    }

    /**
     * Verifies that file attributes (such as last modified time) are preserved during copying.
     *
     * <p>The flatten action uses {@code StandardCopyOption.COPY_ATTRIBUTES} to preserve
     * file metadata.</p>
     *
     * <pre>
     * Initial structure:
     * parent/
     * └── subdir/
     *     └── test.txt  (lastModified: T)
     *
     * After flatten on subdir:
     * parent/
     * ├── test.txt      (lastModified: T - same as original)
     * └── subdir/
     *     └── test.txt  (lastModified: T)
     * </pre>
     */
    def "should preserve file attributes when copying"() {
        given: "a subdirectory with a file"
        File parentDir = tempDir.toFile()
        File subDir = new File(parentDir, "subdir")
        subDir.mkdir()

        File sourceFile = new File(subDir, "test.txt")
        sourceFile.text = "test content"
        long originalLastModified = sourceFile.lastModified()

        when: "execute is called on the subdirectory"
        action.execute(subDir, logger)

        then: "the copied file has the same last modified time"
        File copiedFile = new File(parentDir, "test.txt")
        copiedFile.exists()
        // Allow small time difference due to file system precision
        Math.abs(copiedFile.lastModified() - originalLastModified) < 1000
    }

    /**
     * Tests flattening a complex directory with multiple files and nested subdirectories.
     *
     * <p>This test verifies that all items (both files and directories) are copied correctly
     * and the count is accurate.</p>
     *
     * <pre>
     * Initial structure:
     * parent/
     * └── complex/
     *     ├── file1.txt
     *     ├── file2.txt
     *     ├── file3.txt
     *     └── nested/
     *         └── nested.txt
     *
     * After flatten on complex:
     * parent/
     * ├── file1.txt          (copied from complex)
     * ├── file2.txt          (copied from complex)
     * ├── file3.txt          (copied from complex)
     * ├── nested/            (copied from complex)
     * │   └── nested.txt
     * └── complex/           (original preserved)
     *     ├── file1.txt
     *     ├── file2.txt
     *     ├── file3.txt
     *     └── nested/
     *         └── nested.txt
     * </pre>
     */
    def "should handle multiple files and directories"() {
        given: "a complex directory structure"
        File parentDir = tempDir.toFile()
        File subDir = new File(parentDir, "complex")
        subDir.mkdir()

        // Create multiple files
        new File(subDir, "file1.txt").text = "content1"
        new File(subDir, "file2.txt").text = "content2"
        new File(subDir, "file3.txt").text = "content3"

        // Create a nested directory with file
        File nestedDir = new File(subDir, "nested")
        nestedDir.mkdir()
        new File(nestedDir, "nested.txt").text = "nested"

        when: "execute is called on the complex directory"
        action.execute(subDir, logger)

        then: "all files are copied"
        new File(parentDir, "file1.txt").exists()
        new File(parentDir, "file2.txt").exists()
        new File(parentDir, "file3.txt").exists()

        and: "nested directory is copied"
        new File(parentDir, "nested").exists()
        new File(parentDir, "nested/nested.txt").exists()

        and: "correct count is logged"
        logger.infoMessages.any { it.contains("Copied: 4") }
    }

    /**
     * Tests that the action returns the correct name for display in the UI.
     */
    def "should return correct action name"() {
        expect: "action name is 'Flatten Directory'"
        action.getActionName() == "Flatten Directory"
    }

    /**
     * Tests that the action returns a meaningful description.
     */
    def "should return correct description"() {
        expect: "description mentions copying and flattening"
        action.getDescription().toLowerCase().contains("copying")
        action.getDescription().toLowerCase().contains("flatten")
    }

    /**
     * Test helper class that captures log messages for assertion in tests.
     *
     * <p>Implements {@link ActionLogger} to collect info and error messages
     * during test execution.</p>
     */
    static class TestActionLogger implements ActionLogger {
        List<String> infoMessages = []
        List<String> errorMessages = []

        @Override
        void info(String message) {
            infoMessages.add(message)
            println "INFO: $message"
        }

        @Override
        void error(String message) {
            errorMessages.add(message)
            println "ERROR: $message"
        }

        @Override
        void error(String message, Throwable throwable) {
            errorMessages.add(message + ": " + throwable.message)
            println "ERROR: $message - $throwable"
        }
    }
}
