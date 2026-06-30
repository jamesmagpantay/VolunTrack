package view;

/** Implemented by content panels that reload data when shown via {@link MainFrame}'s CardLayout. */
interface RefreshablePanel {

    /** Reload data from the backend; called on the EDT when the panel is shown. */
    void onDisplay();
}
