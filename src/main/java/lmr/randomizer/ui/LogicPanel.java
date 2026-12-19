package lmr.randomizer.ui;

import lmr.randomizer.ItemAccessibility;
import lmr.randomizer.Settings;
import lmr.randomizer.Translations;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.FlowLayout;

public class LogicPanel extends JPanel {
    private DboostPanel dboostPanel;
    private GlitchPanel glitchPanel;

    private DifficultyPanel difficultyPanel;

    private JCheckBox requireSoftwareComboForKeyFairy;
    private JCheckBox requireIceCapeForLava;
    private JCheckBox requireFlaresForExtinction;
    private JCheckBox subweaponOnlyLogic;
    private JLabel itemAccessibilityLabel;
    private JRadioButton[] itemAccessibilityButtons;

    public LogicPanel() {
        super(new MigLayout("fillx, wrap"));

        dboostPanel = new DboostPanel();
        add(dboostPanel, "growx");

        glitchPanel = new GlitchPanel();
        add(glitchPanel, "growx");

        requireIceCapeForLava = new JCheckBox();
        requireIceCapeForLava.setSelected(Settings.isRequireIceCapeForLava());

        requireFlaresForExtinction = new JCheckBox();
        requireFlaresForExtinction.setSelected(Settings.isRequireFlaresForExtinction());

        requireSoftwareComboForKeyFairy = new JCheckBox();
        requireSoftwareComboForKeyFairy.setSelected(Settings.isRequireSoftwareComboForKeyFairy());

        subweaponOnlyLogic = new JCheckBox();
        subweaponOnlyLogic.setSelected(Settings.isSubweaponOnlyLogic());

        CheckboxContainer checkboxContainer = new CheckboxContainer(2);
        checkboxContainer.add(requireIceCapeForLava);
        checkboxContainer.add(requireFlaresForExtinction);
        checkboxContainer.add(requireSoftwareComboForKeyFairy);
        checkboxContainer.add(subweaponOnlyLogic);
        add(checkboxContainer, "growx, wrap");

        difficultyPanel = new DifficultyPanel();
        add(difficultyPanel, "growx, aligny, wrap");

        itemAccessibilityLabel = new JLabel();
        ButtonGroup itemAccessibilityGroup = new ButtonGroup();
        itemAccessibilityButtons = new JRadioButton[ItemAccessibility.values().length];
        JPanel accessibilityRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        accessibilityRow.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10));
        accessibilityRow.add(itemAccessibilityLabel);
        int buttonIndex = 0;
        for(ItemAccessibility mode : ItemAccessibility.values()) {
            JRadioButton button = new JRadioButton();
            button.setActionCommand(mode.name());
            itemAccessibilityGroup.add(button);
            itemAccessibilityButtons[buttonIndex++] = button;
            accessibilityRow.add(button);
        }
        selectItemAccessibility(Settings.getItemAccessibility());
        add(accessibilityRow, "growx, wrap");

        updateTranslations();
    }

    public void updateTranslations() {
        dboostPanel.updateTranslations();
        glitchPanel.updateTranslations();
        difficultyPanel.updateTranslations();
        requireIceCapeForLava.setText(Translations.getText("logic.requireIceCapeForLava"));
        requireFlaresForExtinction.setText(Translations.getText("logic.requireFlaresForExtinction"));
        requireSoftwareComboForKeyFairy.setText(Translations.getText("logic.requireSoftwareComboForKeyFairy"));
        subweaponOnlyLogic.setText(Translations.getText("logic.subweaponOnlyLogic"));
        itemAccessibilityLabel.setText(Translations.getText("logic.itemAccessibility"));
        for(JRadioButton button : itemAccessibilityButtons) {
            ItemAccessibility mode = ItemAccessibility.valueOf(button.getActionCommand());
            String text = Translations.getText(mode.getTextKey());
            button.setText(text == null ? mode.toString() : text);
        }
    }

    public void updateSettings() {
        dboostPanel.updateSettings();
        glitchPanel.updateSettings();
        difficultyPanel.updateSettings();
        Settings.setRequireIceCapeForLava(requireIceCapeForLava.isSelected(), true);
        Settings.setRequireFlaresForExtinction(requireFlaresForExtinction.isSelected(), true);
        Settings.setRequireSoftwareComboForKeyFairy(requireSoftwareComboForKeyFairy.isSelected(), true);
        Settings.setSubweaponOnlyLogic(subweaponOnlyLogic.isSelected(), true);
        for(JRadioButton button : itemAccessibilityButtons) {
            if(button.isSelected()) {
                Settings.setItemAccessibility(ItemAccessibility.valueOf(button.getActionCommand()), true);
                break;
            }
        }
    }

    public void reloadSettings() {
        dboostPanel.reloadSettings();
        glitchPanel.reloadSettings();
        difficultyPanel.reloadSettings();
        requireIceCapeForLava.setSelected(Settings.isRequireIceCapeForLava());
        requireFlaresForExtinction.setSelected(Settings.isRequireFlaresForExtinction());
        requireSoftwareComboForKeyFairy.setSelected(Settings.isRequireSoftwareComboForKeyFairy());
        subweaponOnlyLogic.setSelected(Settings.isSubweaponOnlyLogic());
        selectItemAccessibility(Settings.getItemAccessibility());
    }

    private void selectItemAccessibility(ItemAccessibility selected) {
        for(JRadioButton button : itemAccessibilityButtons) {
            if(button.getActionCommand().equals(selected.name())) {
                button.setSelected(true);
                return;
            }
        }
    }
}
