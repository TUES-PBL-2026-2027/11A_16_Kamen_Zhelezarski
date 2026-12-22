import { ApiError } from "./api.js";
import { byId } from "./dom.js";
import { closeLobby, openLobby } from "./lobby.js";
import { RoomScreen } from "./roomScreen.js";

const ERROR_MILLISECONDS = 6000;
const SERVER_ERROR = 500;

let hideError;
let opening = Promise.resolve();
const room = new RoomScreen(showError);

function showError(error) {
    console.error(error);
    byId("error").textContent = error instanceof ApiError && error.status < SERVER_ERROR
        ? "Сървърът отказа тази заявка."
        : "Няма връзка със сървъра. Провери дали играта работи и презареди страницата.";
    byId("error").hidden = false;
    clearTimeout(hideError);
    hideError = setTimeout(() => { byId("error").hidden = true; }, ERROR_MILLISECONDS);
}

/** The address holds the open room, for example #3, so that refreshing the page stays in it. */
async function openAddress() {
    closeLobby();
    await room.close();
    const roomId = Number(location.hash.slice(1));
    try {
        await (roomId ? room.open(roomId) : openLobby());
    } catch (error) {
        showError(error);
        if (roomId) {
            location.hash = "";
        }
    }
}

/** One page finishes opening before the next one starts, even if the player clicks quickly. */
function openNext() {
    opening = opening.then(openAddress);
}

addEventListener("hashchange", openNext);
openNext();
