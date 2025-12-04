let stompClient = null;
let roomId = null;
let playerId = null;
let playerName = null;
let userId = null; // User ID from login
let currentBalance = 0;

// Parse URL parameters
function getUrlParams() {
    const params = new URLSearchParams(window.location.search);
    roomId = params.get('roomId');
    playerId = params.get('playerId');
    playerName = decodeURIComponent(params.get('playerName') || '');
    
    if (!roomId || !playerId) {
        alert('Missing room or player information. Redirecting to home.');
        window.location.href = '/index.html';
        return false;
    }
    return true;
}

// Initialize page
function init() {
    if (!getUrlParams()) return;
    
    // Get userId from localStorage
    userId = localStorage.getItem('userId');
    const storedBalance = localStorage.getItem('balance');
    if (storedBalance) {
        currentBalance = parseFloat(storedBalance);
    }
    
    document.getElementById('roomIdDisplay').textContent = roomId;
    document.getElementById('playerNameDisplay').textContent = playerName;
    
    // Show balance if user is logged in
    if (userId) {
        updateBalanceDisplay();
        document.getElementById('balanceDisplay').style.display = 'inline';
        document.getElementById('addBalanceBtn').style.display = 'inline-block';
    }
    
    initResultsModal();
    initBetSection();
    initAddBalanceButton();
    connect();
}

// Connect to WebSocket
function connect() {
    const socket = new SockJS('/ws');
    stompClient = Stomp.over(socket);
    
    stompClient.connect({}, function(frame) {
        console.log('Connected: ' + frame);
        
        // Subscribe to game state updates
        stompClient.subscribe('/topic/game/' + roomId, function(message) {
            const gameState = JSON.parse(message.body);
            updateGameState(gameState);
        });
        
        // Request initial state (optional, can also wait for first broadcast)
        sendAction('JOIN');
    }, function(error) {
        console.error('Connection error:', error);
        setTimeout(connect, 5000); // Retry after 5 seconds
    });
}

// Send action to server
function sendAction(actionType) {
    if (!stompClient || !stompClient.connected) {
        console.error('Not connected to WebSocket');
        return;
    }
    
    const message = {
        type: actionType,
        playerId: playerId,
        playerName: playerName,
        roomId: roomId
    };
    
    stompClient.send('/app/game/' + roomId + '/action', {}, JSON.stringify(message));
}

// Update UI with game state
function updateGameState(gameState) {
    // Update game status
    const statusEl = document.getElementById('gameStatus');
    let statusText = gameState.status;
    if (statusText === 'DEALER_PLAYING') {
        statusText = 'Dealer Playing...';
    } else if (statusText === 'RUNNING') {
        statusText = 'Game Running';
    } else if (statusText === 'WAITING') {
        statusText = 'Waiting for players';
    } else if (statusText === 'FINISHED') {
        statusText = 'Game Finished';
    }
    statusEl.textContent = `Status: ${statusText}`;
    
    // Update dealer section
    updateDealer(gameState);
    
    // Update players list
    updatePlayers(gameState);
    
    // Update scoreboard
    updateScoreboard(gameState);
    
    // Update action buttons
    updateActionButtons(gameState);
    
    // Update bet display
    updateBetDisplay(gameState);
    
    // Update balance if user is logged in
    if (userId) {
        updateBalanceFromServer();
    }
}

// Store previous card counts to detect new cards
let previousDealerCardCount = 0;
let previousPlayerCardCounts = {};
let previousDealerHidden = true;
let resultsModalScheduled = false;

function updateDealer(gameState) {
    // Find dealer position element (on round table)
    let dealerPositionEl = document.querySelector('.dealer-position');
    if (!dealerPositionEl) {
        // Fallback to old dealer-section if round table not found
        dealerPositionEl = document.querySelector('.dealer-section');
    }
    
    const dealerCardsEl = dealerPositionEl ? dealerPositionEl.querySelector('#dealerCards') || dealerPositionEl.querySelector('.cards-container') : document.getElementById('dealerCards');
    const dealerTotalEl = dealerPositionEl ? dealerPositionEl.querySelector('#dealerTotal') || dealerPositionEl.querySelector('.total') : document.getElementById('dealerTotal');
    const dealerActionEl = dealerPositionEl ? dealerPositionEl.querySelector('#dealerAction') || dealerPositionEl.querySelector('.dealer-action') : document.getElementById('dealerAction');
    
    if (!dealerCardsEl || !dealerTotalEl || !dealerActionEl) {
        console.warn('Dealer elements not found');
        return;
    }
    
    // Always show dealer cards if they exist
    const dealerCards = gameState.dealerCards || [];
    const currentCardCount = dealerCards.length;
    const isNewCard = currentCardCount > previousDealerCardCount;
    
    // Only clear and rebuild if card count changed
    if (isNewCard || dealerCardsEl.children.length !== currentCardCount) {
        dealerCardsEl.innerHTML = '';
        
        if (Array.isArray(dealerCards) && dealerCards.length > 0) {
            // Dealer has cards - display them
            dealerCards.forEach((card, index) => {
                const cardEl = document.createElement('div');
                const isNewlyAdded = index >= previousDealerCardCount;
                const isFirstCard = index === 0;
                const isHidden = gameState.dealerHidden && isFirstCard;
                
                if (isHidden) {
                    // Show hidden card (back of card)
                    cardEl.textContent = '🂠';
                    cardEl.className = 'card card-hidden';
                } else {
                    // Show card face
                    if (card && card.display) {
                        cardEl.textContent = card.display;
                    } else if (card && card.rank && card.suit) {
                        // Build card display from rank and suit
                        let rankStr = '';
                        if (card.rank === 'ACE') rankStr = 'A';
                        else if (card.rank === 'JACK') rankStr = 'J';
                        else if (card.rank === 'QUEEN') rankStr = 'Q';
                        else if (card.rank === 'KING') rankStr = 'K';
                        else if (card.value) rankStr = String(card.value);
                        else rankStr = card.rank;
                        
                        let suitStr = '';
                        if (card.suit === 'HEARTS') suitStr = '♥';
                        else if (card.suit === 'DIAMONDS') suitStr = '♦';
                        else if (card.suit === 'CLUBS') suitStr = '♣';
                        else if (card.suit === 'SPADES') suitStr = '♠';
                        else suitStr = card.suit;
                        
                        cardEl.textContent = rankStr + suitStr;
                    } else if (card && typeof card === 'string') {
                        cardEl.textContent = card;
                    } else {
                        console.warn('Unknown card format:', card);
                        cardEl.textContent = '?';
                    }
                    
                    cardEl.className = 'card';
                    
                    // Add animation for new cards - more dramatic dealing animation
                    if (isNewlyAdded) {
                        cardEl.classList.add('dealing');
                        setTimeout(() => {
                            cardEl.classList.remove('dealing');
                            cardEl.classList.add('new-card');
                        }, 1000);
                    }
                }
                
                dealerCardsEl.appendChild(cardEl);
            });
        } else {
            // No cards - show placeholder
            if (gameState.status !== 'WAITING') {
                const placeholder = document.createElement('div');
                placeholder.className = 'card placeholder';
                placeholder.textContent = 'No cards';
                dealerCardsEl.appendChild(placeholder);
            }
        }
        
        previousDealerCardCount = currentCardCount;
    }
    
    // Show dealer action and total with sequential updates
    let totalText = gameState.dealerTotal || 0;
    let actionText = '';
    
    // Check if dealer just revealed cards (was hidden, now visible)
    const justRevealed = previousDealerHidden && !gameState.dealerHidden;
    const gameJustFinished = gameState.status === 'FINISHED' && !gameState.dealerHidden;
    
    // Update previous state
    previousDealerHidden = gameState.dealerHidden;
    
    // If dealer's first card is hidden, don't show total
    if (gameState.dealerHidden) {
        dealerTotalEl.textContent = 'Total: ?';
        dealerActionEl.textContent = '';
        dealerActionEl.className = 'dealer-action';
        resultsModalScheduled = false; // Reset when hidden
    } else if (justRevealed) {
        // Just revealed: Sequential display
        // Step 1: Show cards (already shown above) - cards are visible
        dealerTotalEl.textContent = 'Total: ?';
        dealerActionEl.textContent = '';
        dealerActionEl.className = 'dealer-action';
        
        // Step 2: After 1 second, show total
        setTimeout(() => {
            if (gameState.dealerBlackjack) {
                totalText = '21';
                actionText = 'Blackjack!';
                dealerActionEl.textContent = actionText;
                dealerActionEl.className = 'dealer-action blackjack-action';
            } else {
                totalText = gameState.dealerTotal || 0;
            }
            dealerTotalEl.textContent = 'Total: ' + totalText;
            
            // Step 3: After another 1 second, show results if game is finished
            if (gameState.status === 'FINISHED') {
                setTimeout(() => {
                    if (!resultsModalScheduled) {
                        resultsModalScheduled = true;
                        showResultsModal(gameState);
                    }
                }, 1000);
            }
        }, 1000);
    } else if (gameJustFinished && !resultsModalScheduled) {
        // Game just finished but cards were already visible
        // Show total immediately, then results after 1 second
        if (gameState.dealerBlackjack) {
            totalText = '21';
            actionText = 'Blackjack!';
            dealerActionEl.textContent = actionText;
            dealerActionEl.className = 'dealer-action blackjack-action';
        }
        dealerTotalEl.textContent = 'Total: ' + totalText;
        
        // Show results after 1 second
        resultsModalScheduled = true;
        setTimeout(() => {
            showResultsModal(gameState);
        }, 1000);
    } else if (gameState.dealerBlackjack) {
        totalText = '21';
        actionText = 'Blackjack!';
        dealerActionEl.textContent = actionText;
        dealerActionEl.className = 'dealer-action blackjack-action';
        dealerTotalEl.textContent = 'Total: ' + totalText;
    } else if (gameState.status === 'DEALER_PLAYING') {
        // Show dealer's decision based on total
        if (totalText < 17) {
            actionText = 'HIT - Drawing card...';
            dealerActionEl.textContent = actionText;
            dealerActionEl.className = 'dealer-action hit-action';
        } else if (totalText >= 17 && totalText <= 21) {
            actionText = 'STAND - Dealer stops';
            dealerActionEl.textContent = actionText;
            dealerActionEl.className = 'dealer-action stand-action';
        } else {
            actionText = 'BUSTED!';
            dealerActionEl.textContent = actionText;
            dealerActionEl.className = 'dealer-action busted-action';
        }
        dealerTotalEl.textContent = 'Total: ' + totalText;
    } else {
        dealerActionEl.textContent = '';
        dealerActionEl.className = 'dealer-action';
        dealerTotalEl.textContent = 'Total: ' + totalText;
    }
}

function updatePlayers(gameState) {
    const playersListEl = document.getElementById('playersList');
    playersListEl.innerHTML = '';
    
    gameState.players.forEach((player, index) => {
        // Check if this player has new cards
        const previousCount = previousPlayerCardCounts[player.id] || 0;
        const currentCount = player.cards ? player.cards.length : 0;
        
        const playerCard = document.createElement('div');
        playerCard.className = 'player-position';
        playerCard.setAttribute('data-player-id', player.id);
        
        // Highlight current player's turn
        if (player.id === gameState.currentPlayerId && gameState.status === 'RUNNING') {
            playerCard.classList.add('current-turn');
            playerCard.style.borderColor = '#ffc107';
            playerCard.style.boxShadow = '0 8px 30px rgba(255, 193, 7, 0.5)';
        }
        
        // Add result classes for finished games
        if (gameState.status === 'FINISHED') {
            if (player.status === 'Won' || player.status === 'Blackjack') {
                playerCard.classList.add('player-won');
                playerCard.style.borderColor = '#28a745';
            } else if (player.status === 'Lost' || player.status === 'Busted') {
                playerCard.classList.add('player-lost');
                playerCard.style.borderColor = '#dc3545';
            } else if (player.status === 'Push') {
                playerCard.classList.add('player-push');
                playerCard.style.borderColor = '#6c757d';
            }
        }
        
        const isMe = player.id === playerId;
        const nameText = isMe ? `${player.name} (You)` : player.name;
        
        let totalText = `Total: ${player.total}`;
        if (player.blackjack) {
            totalText += ' (Blackjack!)';
        }
        
        const cardsHtml = player.cards.map((card, cardIndex) => {
            const isNewCard = cardIndex >= previousCount;
            let cardClass = 'card';
            if (isNewCard) {
                cardClass = 'card dealing';
            }
            return `<div class="${cardClass}" style="animation-delay: ${cardIndex * 150}ms">${card.display}</div>`;
        }).join('');
        
        playerCard.innerHTML = `
            <h3>
                <span>${nameText}</span>
                <span class="player-status ${player.status.toLowerCase()}">${player.status}</span>
            </h3>
            <div class="cards-container">
                ${cardsHtml}
            </div>
            <div class="total">${totalText}</div>
        `;
        
        playersListEl.appendChild(playerCard);
        
        // Update previous count
        previousPlayerCardCounts[player.id] = currentCount;
    });
    
    // Results modal is now handled in updateDealer with sequential timing
    // (1s after card, 1s after total, then results)
}

function showResultsModal(gameState) {
    const modal = document.getElementById('resultsModal');
    const resultsList = document.getElementById('resultsList');
    
    resultsList.innerHTML = '';
    
    // Add dealer result
    const dealerResult = document.createElement('div');
    dealerResult.className = 'result-item dealer-result';
    let dealerStatus = '';
    if (gameState.dealerBlackjack) {
        dealerStatus = 'Blackjack!';
    } else if (gameState.dealerTotal > 21) {
        dealerStatus = 'Busted';
    } else {
        dealerStatus = `Total: ${gameState.dealerTotal}`;
    }
    dealerResult.innerHTML = `<strong>Dealer:</strong> ${dealerStatus}`;
    resultsList.appendChild(dealerResult);
    
    // Add player results
    gameState.players.forEach(player => {
        const resultItem = document.createElement('div');
        resultItem.className = 'result-item';
        
        let resultText = '';
        let resultClass = '';
        if (player.status === 'Won' || player.status === 'Blackjack') {
            resultText = 'YOU WIN!';
            resultClass = 'result-won';
        } else if (player.status === 'Lost' || player.status === 'Busted') {
            resultText = 'YOU LOSE';
            resultClass = 'result-lost';
        } else if (player.status === 'Push') {
            resultText = 'PUSH (Tie)';
            resultClass = 'result-push';
        }
        
        resultItem.className = `result-item ${resultClass}`;
        resultItem.innerHTML = `<strong>${player.name}:</strong> ${resultText} (Total: ${player.total})`;
        resultsList.appendChild(resultItem);
    });
    
    modal.style.display = 'flex';
}

// Initialize close results button
function initResultsModal() {
    const closeBtn = document.getElementById('closeResults');
    if (closeBtn) {
        closeBtn.addEventListener('click', function() {
            document.getElementById('resultsModal').style.display = 'none';
        });
    }
}

function updateScoreboard(gameState) {
    const scoreboardSection = document.getElementById('scoreboardSection');
    const scoreboardBody = document.getElementById('scoreboardBody');
    
    // Show scoreboard if game has scores (after at least one round)
    const hasScores = gameState.players.some(p => p.wins > 0 || p.losses > 0 || p.pushes > 0);
    
    if (hasScores) {
        scoreboardSection.style.display = 'block';
        scoreboardBody.innerHTML = '';
        
        // Sort players by wins (descending)
        const sortedPlayers = [...gameState.players].sort((a, b) => {
            if (b.wins !== a.wins) return b.wins - a.wins;
            if (b.pushes !== a.pushes) return b.pushes - a.pushes;
            return a.losses - b.losses;
        });
        
        sortedPlayers.forEach(player => {
            const row = document.createElement('tr');
            const isMe = player.id === playerId;
            const nameText = isMe ? `${player.name} (You)` : player.name;
            
            row.innerHTML = `
                <td>${nameText}</td>
                <td class="score-wins">${player.wins || 0}</td>
                <td class="score-losses">${player.losses || 0}</td>
                <td class="score-pushes">${player.pushes || 0}</td>
            `;
            
            if (isMe) {
                row.classList.add('my-score');
            }
            
            scoreboardBody.appendChild(row);
        });
    } else {
        scoreboardSection.style.display = 'none';
    }
}

function updateActionButtons(gameState) {
    const startBtn = document.getElementById('startBtn');
    const hitBtn = document.getElementById('hitBtn');
    const standBtn = document.getElementById('standBtn');
    const newRoundBtn = document.getElementById('newRoundBtn');
    
    const isHost = gameState.hostPlayerId === playerId;
    const isMyTurn = gameState.currentPlayerId === playerId;
    const isWaiting = gameState.status === 'WAITING';
    const isRunning = gameState.status === 'RUNNING';
    const isFinished = gameState.status === 'FINISHED';
    
    // Find current player to check if they can act
    const currentPlayer = gameState.players.find(p => p.id === playerId);
    const canAct = currentPlayer && !currentPlayer.busted && !currentPlayer.standing && !currentPlayer.blackjack;
    
    // START GAME button
    if (isWaiting && isHost) {
        startBtn.style.display = 'inline-block';
        startBtn.disabled = false;
    } else {
        startBtn.style.display = 'none';
    }
    
    // HIT and STAND buttons
    if (isRunning && isMyTurn && canAct) {
        hitBtn.style.display = 'inline-block';
        standBtn.style.display = 'inline-block';
        hitBtn.disabled = false;
        standBtn.disabled = false;
    } else {
        hitBtn.style.display = 'none';
        standBtn.style.display = 'none';
    }
    
    // NEW ROUND button (only show when game is finished and user is host)
    if (isFinished && isHost) {
        newRoundBtn.style.display = 'inline-block';
        newRoundBtn.disabled = false;
    } else {
        newRoundBtn.style.display = 'none';
    }
}

// Button event listeners
document.addEventListener('DOMContentLoaded', function() {
    init();
    
    document.getElementById('startBtn').addEventListener('click', function() {
        sendAction('START');
    });
    
    document.getElementById('hitBtn').addEventListener('click', function() {
        sendAction('HIT');
    });
    
    document.getElementById('standBtn').addEventListener('click', function() {
        sendAction('STAND');
    });
    
    document.getElementById('newRoundBtn').addEventListener('click', function() {
        sendAction('NEW_ROUND');
    });
});

// Bet and Balance Functions
function initBetSection() {
    const placeBetBtn = document.getElementById('placeBetBtn');
    if (placeBetBtn) {
        placeBetBtn.addEventListener('click', function() {
            placeBet();
        });
    }
}

function initAddBalanceButton() {
    const addBalanceBtn = document.getElementById('addBalanceBtn');
    if (addBalanceBtn) {
        addBalanceBtn.addEventListener('click', function() {
            addBalance(1000);
        });
    }
}

async function placeBet() {
    if (!userId) {
        showBetMessage('Please login to place bets', 'error');
        return;
    }
    
    const betAmountInput = document.getElementById('betAmount');
    const betAmount = parseFloat(betAmountInput.value);
    
    if (!betAmount || betAmount < 10 || betAmount > 5000) {
        showBetMessage('Bet must be between $10 and $5000', 'error');
        return;
    }
    
    if (betAmount > currentBalance) {
        showBetMessage('Insufficient balance', 'error');
        return;
    }
    
    try {
        const response = await fetch('/api/room/bet', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                roomId: roomId,
                playerId: playerId,
                betAmount: betAmount
            })
        });
        
        const data = await response.json();
        
        if (response.ok) {
            showBetMessage('Bet placed successfully!', 'success');
            currentBalance -= betAmount;
            updateBalanceDisplay();
            localStorage.setItem('balance', currentBalance);
            // Request updated game state
            sendAction('JOIN');
        } else {
            showBetMessage(data.error || 'Failed to place bet', 'error');
        }
    } catch (error) {
        showBetMessage('Error: ' + error.message, 'error');
    }
}

async function addBalance(amount) {
    if (!userId) {
        alert('Please login to add balance');
        return;
    }
    
    try {
        const response = await fetch('/api/auth/add-balance', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                userId: userId,
                amount: amount
            })
        });
        
        const data = await response.json();
        
        if (response.ok) {
            currentBalance = parseFloat(data.balance);
            updateBalanceDisplay();
            localStorage.setItem('balance', currentBalance);
        } else {
            alert('Failed to add balance: ' + (data.error || 'Unknown error'));
        }
    } catch (error) {
        alert('Error: ' + error.message);
    }
}

async function updateBalanceFromServer() {
    if (!userId) return;
    
    try {
        const response = await fetch(`/api/auth/user/${userId}`);
        if (response.ok) {
            const data = await response.json();
            currentBalance = parseFloat(data.balance);
            updateBalanceDisplay();
            localStorage.setItem('balance', currentBalance);
        }
    } catch (error) {
        console.error('Failed to update balance:', error);
    }
}

function updateBalanceDisplay() {
    const balanceEl = document.getElementById('balanceAmount');
    if (balanceEl) {
        balanceEl.textContent = '$' + currentBalance.toFixed(2);
    }
}

function updateBetDisplay(gameState) {
    const betSection = document.getElementById('betSection');
    const currentBetDisplay = document.getElementById('currentBetDisplay');
    const currentBetAmount = document.getElementById('currentBetAmount');
    
    // Find current player
    const currentPlayer = gameState.players.find(p => p.id === playerId);
    
    if (!userId) {
        // Hide bet section if not logged in
        if (betSection) betSection.style.display = 'none';
        if (currentBetDisplay) currentBetDisplay.style.display = 'none';
        return;
    }
    
    // Show bet section when game is waiting
    if (gameState.status === 'WAITING') {
        if (betSection) betSection.style.display = 'block';
        if (currentBetDisplay) currentBetDisplay.style.display = 'none';
    } else {
        if (betSection) betSection.style.display = 'none';
        
        // Show current bet if player has placed a bet
        if (currentPlayer && currentPlayer.currentBet && currentPlayer.currentBet > 0) {
            if (currentBetDisplay) {
                currentBetDisplay.style.display = 'block';
                if (currentBetAmount) {
                    currentBetAmount.textContent = '$' + parseFloat(currentPlayer.currentBet).toFixed(2);
                }
            }
        } else {
            if (currentBetDisplay) currentBetDisplay.style.display = 'none';
        }
    }
}

function showBetMessage(text, type) {
    const messageEl = document.getElementById('betMessage');
    if (messageEl) {
        messageEl.textContent = text;
        messageEl.style.color = type === 'success' ? '#28a745' : '#dc3545';
        messageEl.style.fontWeight = '600';
        
        setTimeout(() => {
            messageEl.textContent = '';
        }, 3000);
    }
}

