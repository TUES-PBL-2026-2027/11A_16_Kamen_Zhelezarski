/** Compares two moments of a cycle and names what the player should see and hear. */
export function changesBetween(room, before, after) {
    const kinds = new Map(room.objects.map((object) => [object.number, object.kind]));
    const changes = [];
    after.objects.forEach((object, index) => {
        const earlier = before.objects[index];
        const kind = kinds.get(object.number);
        if (object.active !== earlier.active) {
            changes.push({ type: kind, active: object.active, position: object.position });
        }
        if (!samePlace(object.position, earlier.position)) {
            changes.push({ type: "PUSH", position: object.position });
        }
    });
    after.heroes.forEach((position, hero) => {
        if (!samePlace(position, before.heroes[hero])) {
            changes.push({ type: "WALK", hero, position });
        }
    });
    return changes;
}

export function samePlace(a, b) {
    return a.x === b.x && a.y === b.y;
}
