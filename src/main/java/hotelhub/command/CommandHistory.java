package hotelhub.command;

import hotelhub.audit.AuditLog;
import hotelhub.exception.UndoNotAllowedException;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;

public final class CommandHistory {
    private final Deque<Command> undoStack = new ArrayDeque<>();
    private final Deque<Command> redoStack = new ArrayDeque<>();
    private final AuditLog auditLog;

    public CommandHistory(AuditLog auditLog) {
        this.auditLog = Objects.requireNonNull(auditLog, "auditLog");
    }

    public void execute(Command command) {
        Command value = Objects.requireNonNull(command, "command");
        value.execute();
        undoStack.push(value);
        redoStack.clear();
        auditLog.record("COMMAND EXECUTE " + value.name());
    }

    public void undo() {
        if (undoStack.isEmpty()) {
            throw new UndoNotAllowedException("Nothing to undo");
        }
        Command command = undoStack.peek();
        try {
            command.undo();
            undoStack.pop();
            redoStack.push(command);
            auditLog.record("COMMAND UNDO " + command.name());
        } catch (RuntimeException exception) {
            auditLog.record("COMMAND UNDO REFUSED " + command.name() + " | " + exception.getMessage());
            throw exception;
        }
    }

    public void redo() {
        if (redoStack.isEmpty()) {
            throw new UndoNotAllowedException("Nothing to redo");
        }
        Command command = redoStack.peek();
        try {
            command.execute();
            redoStack.pop();
            undoStack.push(command);
            auditLog.record("COMMAND REDO " + command.name());
        } catch (RuntimeException exception) {
            auditLog.record("COMMAND REDO REFUSED " + command.name() + " | " + exception.getMessage());
            throw exception;
        }
    }

    public int undoCount() { return undoStack.size(); }
    public int redoCount() { return redoStack.size(); }
}
