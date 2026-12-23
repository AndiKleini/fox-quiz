import { findNodeAtLocation, getNodeValue, Node, ParseError, parseTree } from 'jsonc-parser';
import { SessionImportError } from './sessionimporterror';

/**
 * The content of a session file (REQ_11), together with where in the file it was found.
 *
 * The API knows sessions but no file: it locates a violation by its JSON path. Only here can that
 * path be turned into the line the trainer has to look at.
 */
export class SessionFile {

    private constructor(private text: string, private root: Node) { };

    /** Fails with a {@link SessionImportError} if the text is no valid JSON. */
    static parse(text: string): SessionFile {
        const errors: ParseError[] = [];
        const root = parseTree(text, errors, { disallowComments: true, allowTrailingComma: false });
        if (!root || errors.length > 0) {
            // the parser continues after an error, so only the first one is reliable
            const line = lineAt(text, errors[0]?.offset ?? 0);
            throw new SessionImportError('invalid', [{ line, location: '$', rule: 'must be valid JSON' }]);
        }
        return new SessionFile(text, root);
    }

    public get content(): unknown {
        return getNodeValue(this.root);
    }

    /**
     * The line at which the element at a JSON path like `$[0].questions[2].title` starts, counted
     * from 1. If there is no such element, it is the line of the closest one enclosing it.
     */
    public lineOf(location: string): number {
        const path = segmentsOf(location);
        for (let length = path.length; length > 0; length--) {
            const node = findNodeAtLocation(this.root, path.slice(0, length));
            if (node) {
                return lineAt(this.text, node.offset);
            }
        }
        return lineAt(this.text, this.root.offset);
    }
}

function segmentsOf(location: string): (string | number)[] {
    return [...location.matchAll(/\.([^.[\]]+)|\[(\d+)\]/g)]
        .map(([, property, index]) => property ?? Number(index));
}

function lineAt(text: string, offset: number): number {
    return text.slice(0, offset).split(/\r\n|\r|\n/).length;
}
