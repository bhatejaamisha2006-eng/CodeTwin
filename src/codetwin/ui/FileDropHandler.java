package codetwin.ui;

import javax.swing.TransferHandler;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.function.Consumer;

/** Accepts files dragged from Finder or Explorer and passes them to a callback. */
@SuppressWarnings("serial")                 /* Swing windows are never saved to disk */
class FileDropHandler extends TransferHandler {

    private final Consumer<List<File>> onDrop;

    FileDropHandler(Consumer<List<File>> onDrop) {
        this.onDrop = onDrop;
    }

    @Override
    public boolean canImport(TransferSupport support) {
        return support.isDataFlavorSupported(DataFlavor.javaFileListFlavor);
    }

    @Override
    public boolean importData(TransferSupport support) {
        if (!canImport(support))
            return false;
        try {
            List<?> dropped = (List<?>) support.getTransferable().getTransferData(DataFlavor.javaFileListFlavor);
            onDrop.accept(dropped.stream().filter(File.class::isInstance).map(File.class::cast).toList());
            return true;
        } catch (UnsupportedFlavorException | IOException e) {
            return false;
        }
    }
}
