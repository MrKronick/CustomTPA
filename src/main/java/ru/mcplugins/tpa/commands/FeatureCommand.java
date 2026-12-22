package ru.mcplugins.tpa.commands;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;

import java.util.Collections;
import java.util.List;

public class FeatureCommand extends Command {

    public interface Handler {
        boolean run(CommandSender sender, String[] args);
    }

    public interface Completer {
        List<String> complete(CommandSender sender, String[] args);
    }

    private final Handler handler;
    private final Completer completer;

    public FeatureCommand(String name, String description, String usage, Handler handler, Completer completer) {
        super(name);
        setDescription(description);
        setUsage(usage);
        this.handler = handler;
        this.completer = completer;
    }

    @Override
    public boolean execute(CommandSender sender, String label, String[] args) {
        return handler.run(sender, args);
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String alias, String[] args) {
        return completer == null ? Collections.emptyList() : completer.complete(sender, args);
    }
}
