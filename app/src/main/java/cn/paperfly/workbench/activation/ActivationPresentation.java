package cn.paperfly.workbench.activation;

final class ActivationPresentation {
    enum PrimaryAction { CONNECT,ENTER_WORKBENCH }
    private ActivationPresentation(){}
    static PrimaryAction primaryAction(boolean ready){return ready?PrimaryAction.ENTER_WORKBENCH:PrimaryAction.CONNECT;}
}
