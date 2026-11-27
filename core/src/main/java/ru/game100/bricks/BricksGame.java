package ru.game100.bricks;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;

public class BricksGame extends ApplicationAdapter {
    private static final float WORLD_WIDTH = 480f;
    private static final float WORLD_HEIGHT = 640f;
    private static final float FIELD_LEFT = 24f;
    private static final float FIELD_RIGHT = WORLD_WIDTH - FIELD_LEFT;
    private static final float FIELD_BOTTOM = 24f;
    private static final float FIELD_TOP = 552f;
    private static final float PADDLE_Y = 48f;
    private static final float PADDLE_WIDTH = 96f;
    private static final float BALL_RADIUS = 7f;
    private static final float BALL_SPEED = 330f;
    private static final float MAX_STEP = 1f / 120f;
    private static final int ROWS = 3;
    private static final int COLUMNS = 7;
    private static final int BRICK_COUNT = ROWS * COLUMNS;

    private static final Color OUTSIDE = Color.valueOf("080e1d");
    private static final Color FIELD = Color.valueOf("111d35");
    private static final Color FIELD_EDGE = Color.valueOf("263650");
    private static final Color TEXT = Color.valueOf("eaf3ff");
    private static final Color MUTED = Color.valueOf("b1c1d9");
    private static final Color PADDLE = Color.valueOf("80f3dd");
    private static final Color[] BRICK_COLORS = {
        Color.valueOf("ffa76d"), Color.valueOf("ff7797"), Color.valueOf("76adff")
    };

    private enum Round { READY, PLAYING, WON, LOST }

    private final FitViewport viewport = new FitViewport(WORLD_WIDTH, WORLD_HEIGHT);
    private final Rectangle paddle = new Rectangle(0f, PADDLE_Y, PADDLE_WIDTH, 15f);
    private final Rectangle[] bricks = new Rectangle[BRICK_COUNT];
    private final Vector2 pointer = new Vector2();
    private final Vector2 ball = new Vector2();
    private final Vector2 velocity = new Vector2();
    private final Rectangle ballBounds = new Rectangle();

    private ShapeRenderer shapes;
    private SpriteBatch batch;
    private BitmapFont font;
    private Round round;
    private int remainingBricks;
    private int activePointer = -1;

    @Override
    public void create() {
        shapes = new ShapeRenderer();
        batch = new SpriteBatch();
        font = new BitmapFont();
        resetRound();
        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override
            public boolean mouseMoved(int x, int y) {
                movePaddle(x, y);
                return true;
            }

            @Override
            public boolean touchDown(int x, int y, int pointerId, int button) {
                if (activePointer != -1 || button > Input.Buttons.LEFT) return false;
                activePointer = pointerId;
                movePaddle(x, y);
                handleAction();
                return true;
            }

            @Override
            public boolean touchDragged(int x, int y, int pointerId) {
                if (pointerId != activePointer) return false;
                movePaddle(x, y);
                return true;
            }

            @Override
            public boolean touchUp(int x, int y, int pointerId, int button) {
                return releasePointer(pointerId);
            }

            @Override
            public boolean touchCancelled(int x, int y, int pointerId, int button) {
                return releasePointer(pointerId);
            }

            @Override
            public boolean keyDown(int keycode) {
                if (keycode != Input.Keys.SPACE) return false;
                handleAction();
                return true;
            }
        });
    }

    private boolean releasePointer(int pointerId) {
        if (pointerId != activePointer) return false;
        activePointer = -1;
        return true;
    }

    private void resetRound() {
        for (int row = 0; row < ROWS; row++) {
            for (int column = 0; column < COLUMNS; column++) {
                float x = 36f + column * 59f;
                float y = 506f - row * 29f;
                bricks[row * COLUMNS + column] = new Rectangle(x, y, 54f, 21f);
            }
        }
        remainingBricks = BRICK_COUNT;
        paddle.x = (WORLD_WIDTH - paddle.width) / 2f;
        velocity.set(0f, 0f);
        round = Round.READY;
        restBallOnPaddle();
    }

    private void handleAction() {
        if (round == Round.WON || round == Round.LOST) {
            resetRound();
        } else if (round == Round.READY) {
            velocity.set(0.35f, 1f).setLength(BALL_SPEED);
            round = Round.PLAYING;
        }
    }

    private void movePaddle(int screenX, int screenY) {
        viewport.unproject(pointer.set(screenX, screenY));
        paddle.x = MathUtils.clamp(
            pointer.x - paddle.width / 2f, FIELD_LEFT, FIELD_RIGHT - paddle.width
        );
        if (round == Round.READY) restBallOnPaddle();
    }

    private void restBallOnPaddle() {
        ball.set(paddle.x + paddle.width / 2f, paddle.y + paddle.height + BALL_RADIUS + 1f);
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void render() {
        if (round == Round.PLAYING) updateBall(Gdx.graphics.getDeltaTime());
        draw();
    }

    private void updateBall(float delta) {
        // Limit catch-up after a long frame and split normal frames into short steps.
        float timeLeft = Math.min(delta, 1f / 20f);
        while (timeLeft > 0f && round == Round.PLAYING) {
            float step = Math.min(timeLeft, MAX_STEP);
            moveBall(step);
            timeLeft -= step;
        }
    }

    private void moveBall(float step) {
        float oldX = ball.x;
        ball.x += velocity.x * step;
        if (ball.x < FIELD_LEFT + BALL_RADIUS || ball.x > FIELD_RIGHT - BALL_RADIUS) {
            ball.x = MathUtils.clamp(ball.x, FIELD_LEFT + BALL_RADIUS, FIELD_RIGHT - BALL_RADIUS);
            velocity.x = -velocity.x;
        }
        if (removeHitBrick()) {
            ball.x = oldX;
            velocity.x = -velocity.x;
        }

        float oldY = ball.y;
        ball.y += velocity.y * step;
        if (ball.y > FIELD_TOP - BALL_RADIUS) {
            ball.y = FIELD_TOP - BALL_RADIUS;
            velocity.y = -velocity.y;
        }
        if (removeHitBrick()) {
            ball.y = oldY;
            velocity.y = -velocity.y;
        }

        bounceOffPaddle(oldY);
        if (ball.y + BALL_RADIUS < FIELD_BOTTOM) round = Round.LOST;
    }

    private boolean removeHitBrick() {
        // The ball is drawn as a circle. A small square is enough for this example's hitbox.
        ballBounds.set(ball.x - BALL_RADIUS, ball.y - BALL_RADIUS, BALL_RADIUS * 2f, BALL_RADIUS * 2f);
        for (int i = 0; i < bricks.length; i++) {
            Rectangle brick = bricks[i];
            if (brick != null && brick.overlaps(ballBounds)) {
                bricks[i] = null;
                remainingBricks--;
                if (remainingBricks == 0) round = Round.WON;
                return true;
            }
        }
        return false;
    }

    private void bounceOffPaddle(float oldY) {
        float paddleTop = paddle.y + paddle.height;
        boolean crossedTop = oldY - BALL_RADIUS >= paddleTop && ball.y - BALL_RADIUS <= paddleTop;
        boolean withinPaddle = ball.x + BALL_RADIUS > paddle.x
            && ball.x - BALL_RADIUS < paddle.x + paddle.width;
        if (velocity.y >= 0f || !crossedTop || !withinPaddle) return;

        ball.y = paddleTop + BALL_RADIUS;
        float paddleCenter = paddle.x + paddle.width / 2f;
        float hit = MathUtils.clamp((ball.x - paddleCenter) / (paddle.width / 2f), -1f, 1f);
        velocity.set(hit, 1f).setLength(BALL_SPEED);
    }

    private void draw() {
        ScreenUtils.clear(OUTSIDE);
        viewport.apply();
        shapes.setProjectionMatrix(viewport.getCamera().combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(FIELD);
        shapes.rect(FIELD_LEFT, FIELD_BOTTOM, FIELD_RIGHT - FIELD_LEFT, FIELD_TOP - FIELD_BOTTOM);
        shapes.setColor(FIELD_EDGE);
        shapes.rect(FIELD_LEFT, FIELD_TOP, FIELD_RIGHT - FIELD_LEFT, 2f);
        shapes.rect(FIELD_LEFT - 2f, FIELD_BOTTOM, 2f, FIELD_TOP - FIELD_BOTTOM);
        shapes.rect(FIELD_RIGHT, FIELD_BOTTOM, 2f, FIELD_TOP - FIELD_BOTTOM);

        for (int i = 0; i < bricks.length; i++) {
            Rectangle brick = bricks[i];
            if (brick == null) continue;
            shapes.setColor(BRICK_COLORS[i / COLUMNS]);
            shapes.rect(brick.x, brick.y, brick.width, brick.height);
        }
        shapes.setColor(PADDLE);
        shapes.rect(paddle.x, paddle.y, paddle.width, paddle.height);
        shapes.setColor(TEXT);
        shapes.circle(ball.x, ball.y, BALL_RADIUS, 24);
        shapes.end();

        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        font.setColor(TEXT);
        font.getData().setScale(2f);
        font.draw(batch, "BRICKS", FIELD_LEFT, 618f);
        font.getData().setScale(1.2f);
        font.draw(batch, (BRICK_COUNT - remainingBricks) + " / " + BRICK_COUNT,
            0f, 613f, FIELD_RIGHT, Align.right, false);
        if (round == Round.READY) drawMessage("Ready?", "Click, tap or press Space to launch");
        if (round == Round.WON) drawMessage("You win!", "Click, tap or press Space for a new round");
        if (round == Round.LOST) drawMessage("Ball missed", "Click, tap or press Space to try again");
        batch.end();
    }

    private void drawMessage(String title, String hint) {
        font.setColor(TEXT);
        font.getData().setScale(2.1f);
        font.draw(batch, title, 0f, 355f, WORLD_WIDTH, Align.center, false);
        font.setColor(MUTED);
        font.getData().setScale(1.1f);
        font.draw(batch, hint, 0f, 319f, WORLD_WIDTH, Align.center, false);
    }

    @Override
    public void pause() {
        activePointer = -1;
    }

    @Override
    public void dispose() {
        Gdx.input.setInputProcessor(null);
        font.dispose();
        batch.dispose();
        shapes.dispose();
    }
}
