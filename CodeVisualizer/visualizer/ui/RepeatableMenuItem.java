package visualizer.ui;

import javax.swing.JMenuItem;
import java.awt.event.MouseEvent;

public class RepeatableMenuItem extends JMenuItem {

    public RepeatableMenuItem(String text) {
        super(text);
    }

    @Override
    protected void processMouseEvent(MouseEvent e) {
        if (e.getID() == MouseEvent.MOUSE_RELEASED && contains(e.getPoint()))
            doClick();
        else
            super.processMouseEvent(e);
    }
}
