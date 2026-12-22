/*
 * Copyright (c) 2026, AoceanP <https://github.com/AoceanP>
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package com.immersiveskilling.kit.paint;

import com.immersiveskilling.kit.core.Checks;
import com.immersiveskilling.kit.core.GameUnits;
import com.immersiveskilling.kit.core.Motion;
import com.immersiveskilling.kit.particles.Particle;
import com.immersiveskilling.kit.particles.Particles;
import java.awt.BasicStroke;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;

/**
 * WHAT: The shared particle painter: the drawing pieces every Immersive overlay is built from.
 * FUNCTION: Holds a Glow (the baked soft and lit pictures) and the plugin's Projector, plus two look switches: lit
 * (lights get a white-hot heart instead of a flat puff) and detailed (star glints get diagonal arms). Its methods
 * each draw one piece: a light, a soft puff, a solid dot, a star glint, a fading streak, a particle's trail, a
 * puff sized in world units, a splash ring, an oval or ring lying flat on the ground, and a soft shadow under
 * something in the air. lensScale() and pixelsPerUnit() let a plugin size pixel-drawn shapes with the camera's zoom.
 * WHY: The plugins each drew these pieces their own way, so the same spark looked different in each and a fix in
 * one never reached the rest. The kinds and which pieces they use stay in each plugin, so moving a plugin onto the
 * painter changes nothing players see; new HD effects are built from these same pieces. Taken from Immersive
 * World, where it was proven first.
 * PRE: Client thread, while rendering. Unless a method says otherwise, g is in plain screen pixels (no scaling).
 * Hiding behind walls stays the plugin's own check, made before it calls a piece, as World does.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Not applicable; see each method.
 */
public final class ParticlePainter
{
	/** A lit glint's halo radius, as a multiple of its arm's length. */
	public static final double GLINT_HALO = 1.6;
	/** How strong a lit glint's halo is. */
	public static final double GLINT_HALO_ALPHA = 0.35;
	/** How far a glint's diagonal arms reach along each axis, as a part of the straight arm (about 0.7 as long). */
	public static final double GLINT_DIAGONAL = 0.5;
	/** How long a glint's arms are at their shortest, in pixels. */
	public static final double GLINT_MIN_ARM = 1;
	/** How thick a glint's arms are, in pixels. */
	public static final float GLINT_LINE = 1.2f;
	/** How far back along its path a default trail reaches, in seconds of travel. */
	public static final double TRAIL_SECONDS = 0.15;
	/** How thick a default trail is, in pixels. */
	public static final float TRAIL_LINE = 1.2f;
	/** How strong a default trail is at its head. */
	public static final double TRAIL_ALPHA = 0.7;
	/** A streak shorter than this, in pixels, isn't drawn: it would be a blot. */
	public static final double TRAIL_MIN_PIXELS = 1;
	/** How flat shadows and splash ripples are: their height as a part of their width. */
	public static final double GROUND_FLAT = 0.4;
	/** At this height above the ground, in local units, a shadow has faded away. */
	public static final double SHADOW_HEIGHT = 400;
	/** The smallest radius a world-sized puff is drawn at, in pixels. */
	public static final double MIN_PUFF_PIXELS = 2;
	/** A splash ring's radius when it starts, as a multiple of its size (World's SPLASH_RING_START). */
	public static final double SPLASH_RING_START = 1.5;
	/** How much a splash ring's radius grows, as a multiple of its size (World's SPLASH_RING_GROW). */
	public static final double SPLASH_RING_GROW = 7;
	/** How strong a splash ring is when it starts (World's SPLASH_RING_ALPHA). */
	public static final double SPLASH_RING_ALPHA = 0.7;
	/** How thick a splash ring is, in pixels (World's DRIP_LINE). */
	public static final float SPLASH_RING_LINE = 1.2f;
	/** How many points a ring on the ground is drawn with (World's RIPPLE_POINTS). */
	public static final int GROUND_RING_POINTS = 32;
	/** The usual thickness of a ring on the ground, in pixels (World's RIPPLE_LINE). */
	public static final float GROUND_LINE = 1.5f;
	/** The fewest points an oval on the ground can have. */
	public static final int MIN_OVAL_POINTS = 3;
	/** The stroke for a glint's arms: made once, since a stroke never changes. */
	private static final BasicStroke GLINT_STROKE = new BasicStroke(GLINT_LINE, BasicStroke.CAP_ROUND,
		BasicStroke.JOIN_ROUND);
	/** The stroke for a splash ring: made once. */
	private static final BasicStroke SPLASH_RING_STROKE = new BasicStroke(SPLASH_RING_LINE);
	/** How far to the side pixelsPerUnit() measures, in local units: one tile. */
	public static final double LENS_STEP = GameUnits.TILE_SIZE;
	/** Pixels per local unit at which lensScale() returns 1. */
	public static final double LENS_REFERENCE = 0.35;
	/** The smallest lensScale(), however far the camera is zoomed out. */
	public static final double LENS_MIN = 0.6;
	/** The largest lensScale(), however far the camera is zoomed in. */
	public static final double LENS_MAX = 1.8;

	/** The baked soft and lit pictures. */
	private final Glow glow;
	/** Turns world spots into screen spots for the plugin. */
	private final Projector projector;
	/** Whether lights get a white-hot heart (true) or are drawn as plain soft puffs (false); set from any thread. */
	private volatile boolean lit = true;
	/** Whether glints get diagonal arms as well as straight ones; set from any thread. */
	private volatile boolean detailed = true;

	/**
	 * WHAT: A painter with its own Glow.
	 * FUNCTION: this(projector, new Glow()).
	 * WHY: Most overlays need just one painter.
	 * PRE: projector is not null.
	 * POST: The painter is ready, lit and detailed.
	 * RETURN: Not applicable.
	 * THROWS: NullPointerException if projector is null.
	 */
	public ParticlePainter(Projector projector)
	{
		this(projector, new Glow());
	}

	/**
	 * WHAT: A painter sharing a Glow with others.
	 * FUNCTION: Keeps both.
	 * WHY: Two overlays in one plugin can share one cache of pictures.
	 * PRE: Neither is null.
	 * POST: The painter is ready, lit and detailed.
	 * RETURN: Not applicable.
	 * THROWS: NullPointerException if either is null.
	 */
	public ParticlePainter(Projector projector, Glow glow)
	{
		this.projector = Checks.notNull(projector, "projector");
		this.glow = Checks.notNull(glow, "glow");
	}

	/**
	 * WHAT: The painter's Glow.
	 * FUNCTION: Returns it.
	 * WHY: A plugin drawing its own shape may still want a soft halo from the same cache.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the Glow
	 * THROWS: Nothing.
	 */
	public Glow getGlow()
	{
		return glow;
	}

	/**
	 * WHAT: Whether lights get a white-hot heart.
	 * FUNCTION: Returns the switch.
	 * WHY: Plugins with a quality setting read it back.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true if lit
	 * THROWS: Nothing.
	 */
	public boolean isLit()
	{
		return lit;
	}

	/**
	 * WHAT: Turns white-hot hearts on or off.
	 * FUNCTION: Sets the switch; light() and glint() follow it from their next call.
	 * WHY: A plugin's low quality setting draws lights as plain puffs.
	 * PRE: Any thread: the switch is volatile, so a settings change seen off the client thread takes effect from
	 * the next frame.
	 * POST: The switch is set.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void setLit(boolean lit)
	{
		this.lit = lit;
	}

	/**
	 * WHAT: Whether glints get diagonal arms.
	 * FUNCTION: Returns the switch.
	 * WHY: Plugins with a quality setting read it back.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true if detailed
	 * THROWS: Nothing.
	 */
	public boolean isDetailed()
	{
		return detailed;
	}

	/**
	 * WHAT: Turns the finer details on or off.
	 * FUNCTION: Sets the switch; glint() follows it from its next call.
	 * WHY: A plugin's low quality setting skips the extra strokes.
	 * PRE: Any thread, as setLit().
	 * POST: The switch is set.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void setDetailed(boolean detailed)
	{
		this.detailed = detailed;
	}

	/**
	 * WHAT: A glowing light at a spot.
	 * FUNCTION: Glow.light() when lit, Glow.soft() when not.
	 * WHY: Embers, motes, fireflies and the halos of sparks.
	 * PRE: r in pixels; alpha 0 to 1.
	 * POST: The light is drawn; g's settings are as they were.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void light(Graphics2D g, double x, double y, double r, int rgb, double alpha)
	{
		if (lit)
		{
			glow.light(g, x, y, r, rgb, alpha);
			return;
		}
		glow.soft(g, x, y, r, rgb, alpha);
	}

	/**
	 * WHAT: A soft round puff at a spot.
	 * FUNCTION: Glow.soft().
	 * WHY: Dust, smoke, steam and mist.
	 * PRE: r in pixels; alpha 0 to 1.
	 * POST: The puff is drawn; g's settings are as they were.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void soft(Graphics2D g, double x, double y, double r, int rgb, double alpha)
	{
		glow.soft(g, x, y, r, rgb, alpha);
	}

	/**
	 * WHAT: A solid round dot.
	 * FUNCTION: Fills a circle of radius r in the colour at the alpha, then puts g's paint back.
	 * WHY: The hard cores of sparks and embers, droplets and grit.
	 * PRE: r in pixels; alpha 0 to 1.
	 * POST: The dot is drawn; g's paint is as it was.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void dot(Graphics2D g, double x, double y, double r, int rgb, double alpha)
	{
		if (!(r > 0) || !(alpha > 0))
		{
			return;
		}
		Paint before = g.getPaint();
		g.setColor(Colours.colour(rgb, alpha));
		g.fill(new Ellipse2D.Double(x - r, y - r, r + r, r + r));
		g.setPaint(before);
	}

	/**
	 * WHAT: A star glint: a twinkle with straight arms, and diagonal ones when detailed.
	 * FUNCTION: The arms reach GLINT_MIN_ARM plus size times shine. When lit, a light halo GLINT_HALO times the
	 * arm's length in radius sits behind them; when detailed, two diagonal arms cross them, reaching GLINT_DIAGONAL
	 * of the arm along each axis (about 0.7 as long).
	 * WHY: Gems, metal, rare moments and the sparkle on water all read as a star, not a dot.
	 * PRE: size in pixels; shine 0 to 1 (both its length and its alpha). Nothing is drawn for a shine of 0 or
	 * NaN, or a spot or size that isn't a real number.
	 * POST: The glint is drawn; g's paint and stroke are as they were.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void glint(Graphics2D g, double x, double y, double size, double shine, int rgb)
	{
		if (!(shine > 0) || !Double.isFinite(x + y + size))
		{
			return;
		}
		double arm = GLINT_MIN_ARM + size * shine;
		if (lit)
		{
			glow.light(g, x, y, arm * GLINT_HALO, rgb, shine * GLINT_HALO_ALPHA);
		}
		Paint paint = g.getPaint();
		Stroke stroke = g.getStroke();
		g.setStroke(GLINT_STROKE);
		g.setColor(Colours.colour(rgb, shine));
		g.draw(new Line2D.Double(x - arm, y, x + arm, y));
		g.draw(new Line2D.Double(x, y - arm, x, y + arm));
		if (detailed)
		{
			double slant = arm * GLINT_DIAGONAL;
			g.draw(new Line2D.Double(x - slant, y - slant, x + slant, y + slant));
			g.draw(new Line2D.Double(x - slant, y + slant, x + slant, y - slant));
		}
		g.setStroke(stroke);
		g.setPaint(paint);
	}

	/**
	 * WHAT: A streak that fades from clear at its tail to the colour at its head.
	 * FUNCTION: Skips a streak shorter than TRAIL_MIN_PIXELS, or with a line width below 0 or NaN; otherwise draws
	 * a round-capped line with a gradient from fully clear at (tailX, tailY) to the colour at alpha at (headX,
	 * headY).
	 * WHY: Sparks, embers and anything fast leave a trail; a gradient makes it read as motion, not a stick.
	 * PRE: line in pixels, 0 or more; alpha 0 to 1.
	 * POST: The streak is drawn; g's paint and stroke are as they were.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void streak(Graphics2D g, double tailX, double tailY, double headX, double headY, float line, int rgb,
		double alpha)
	{
		if (!(alpha > 0) || !(line >= 0) || !(Math.hypot(headX - tailX, headY - tailY) >= TRAIL_MIN_PIXELS))
		{
			return;
		}
		Paint paint = g.getPaint();
		Stroke stroke = g.getStroke();
		g.setStroke(new BasicStroke(line, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.setPaint(new GradientPaint((float) tailX, (float) tailY, Colours.colour(rgb, 0), (float) headX,
			(float) headY, Colours.colour(rgb, alpha)));
		g.draw(new Line2D.Double(tailX, tailY, headX, headY));
		g.setStroke(stroke);
		g.setPaint(paint);
	}

	/**
	 * WHAT: A particle's trail with the default look.
	 * FUNCTION: trail(g, p, x, y, TRAIL_SECONDS, TRAIL_LINE, rgb, alpha * TRAIL_ALPHA).
	 * WHY: World's embers use exactly this. Which kinds get a trail is the plugin's choice (World: embers only).
	 * PRE: As the full trail().
	 * POST: As the full trail().
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void trail(Graphics2D g, Particle<?> p, double x, double y, int rgb, double alpha)
	{
		trail(g, p, x, y, TRAIL_SECONDS, TRAIL_LINE, rgb, alpha * TRAIL_ALPHA);
	}

	/**
	 * WHAT: A particle's trail: a streak back to where it was a moment ago.
	 * FUNCTION: Projects the spot seconds back along its velocity and draws streak() from there to (x, y). Skips it
	 * if that spot doesn't project.
	 * WHY: The trail follows the particle's real path in the world, so it bends with the camera.
	 * PRE: (x, y) is where p is on screen; seconds is not negative; line in pixels, 0 or more; alpha 0 to 1.
	 * POST: The trail may be drawn; g's paint and stroke are as they were.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void trail(Graphics2D g, Particle<?> p, double x, double y, double seconds, float line, int rgb,
		double alpha)
	{
		Point2D was = projector.project(p.x - p.vx * seconds, p.y - p.vy * seconds, p.z - p.vz * seconds);
		if (was == null)
		{
			return;
		}
		streak(g, was.getX(), was.getY(), x, y, line, rgb, alpha);
	}

	/**
	 * WHAT: How many pixels a length in the world covers at a spot, measured across the ground.
	 * FUNCTION: Projects the spot moved units along x and returns the distance on screen from (screenX, screenY),
	 * or 0 if that spot doesn't project.
	 * WHY: Puffs and rings are sized in the world, so they shrink as the camera pulls back.
	 * PRE: (screenX, screenY) is where (x, y, z) is on screen.
	 * POST: Nothing changes.
	 * RETURN: the length in pixels, or 0
	 * THROWS: Nothing.
	 */
	public double pixels(double x, double y, double z, double screenX, double screenY, double units)
	{
		Point2D edge = projector.project(x + units, y, z);
		return edge == null ? 0 : Math.hypot(edge.getX() - screenX, edge.getY() - screenY);
	}

	/**
	 * WHAT: A soft puff whose radius is set in world units.
	 * FUNCTION: Turns units into pixels with pixels() (at least MIN_PUFF_PIXELS) and draws soft() there.
	 * WHY: Smoke and dust should be the same size in the world whatever the zoom.
	 * PRE: (screenX, screenY) is where (x, y, z) is on screen; strength 0 to 1.
	 * POST: The puff is drawn; g's settings are as they were.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void puff(Graphics2D g, double x, double y, double z, double screenX, double screenY, double units,
		int rgb, double strength)
	{
		double r = Math.max(MIN_PUFF_PIXELS, pixels(x, y, z, screenX, screenY, units));
		glow.soft(g, screenX, screenY, r, rgb, strength);
	}

	/**
	 * WHAT: A splash ring: a flat ring that widens and fades, drawn on the screen.
	 * FUNCTION: time 0 to 1 sets the ring's radius from SPLASH_RING_START to SPLASH_RING_START + SPLASH_RING_GROW
	 * sizes (eased out) and its strength from SPLASH_RING_ALPHA times alpha down to nothing. Its height is
	 * GROUND_FLAT of its width.
	 * WHY: Where a drop or a catch lands on water. It's cheap: for rings that must lie true on the ground at any
	 * camera angle, use groundRing().
	 * PRE: (x, y) is the spot on screen; size in pixels; alpha 0 to 1.
	 * POST: The ripple is drawn; g's paint and stroke are as they were.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void splashRing(Graphics2D g, double x, double y, double time, double size, int rgb, double alpha)
	{
		double ring = Motion.clamp(time);
		double radius = (SPLASH_RING_START + SPLASH_RING_GROW * Motion.easeOut(ring)) * size;
		double strength = alpha * SPLASH_RING_ALPHA * (1 - ring);
		if (!(radius > 0) || !(strength > 0))
		{
			return;
		}
		double tall = radius * GROUND_FLAT;
		Paint paint = g.getPaint();
		Stroke stroke = g.getStroke();
		g.setStroke(SPLASH_RING_STROKE);
		g.setColor(Colours.colour(rgb, strength));
		g.draw(new Ellipse2D.Double(x - radius, y - tall, radius * 2, tall * 2));
		g.setStroke(stroke);
		g.setPaint(paint);
	}

	/**
	 * WHAT: An oval lying flat in the world, as a shape on the screen.
	 * FUNCTION: Projects points round the centre at height z, a long radius along the heading and a short one
	 * across it, and joins them. If any point doesn't project, there's no shape (an oval cut in half looks broken).
	 * WHY: Footprints, puddles and rings lie on the ground, so they must tilt and shrink with the camera like the
	 * ground does. From World's groundOval(), with the height added.
	 * PRE: Radii in local units; heading in radians from +x; points is MIN_OVAL_POINTS or more.
	 * POST: Nothing changes.
	 * RETURN: the closed shape, or null when it can't be fully projected
	 * THROWS: IllegalArgumentException if points is below MIN_OVAL_POINTS.
	 */
	public Path2D groundOval(double x, double y, double z, double along, double across, double heading, int points)
	{
		Checks.atLeast(points, MIN_OVAL_POINTS, "points");
		Path2D path = new Path2D.Double();
		double cos = Math.cos(heading);
		double sin = Math.sin(heading);
		for (int i = 0; i < points; i++)
		{
			double angle = Particles.FULL_CIRCLE * i / points;
			double a = Math.cos(angle) * along;
			double b = Math.sin(angle) * across;
			Point2D p = projector.project(x + a * cos - b * sin, y + a * sin + b * cos, z);
			if (p == null)
			{
				return null;
			}
			if (i == 0)
			{
				path.moveTo(p.getX(), p.getY());
			}
			else
			{
				path.lineTo(p.getX(), p.getY());
			}
		}
		path.closePath();
		return path;
	}

	/**
	 * WHAT: A ring lying flat in the world, drawn true at any camera angle.
	 * FUNCTION: groundOval() as a circle of GROUND_RING_POINTS points, drawn with a plain line of the given width
	 * (the default joins, as World's ground rings). Nothing is drawn if the ring can't be fully projected or the
	 * line width is below 0 or NaN.
	 * WHY: Shockwaves, landing rings and ripples should lie on the ground like a real ring, foreshortened with
	 * the camera, not stand up as an oval stuck to the screen.
	 * PRE: radius in local units, above 0; line in pixels, 0 or more (GROUND_LINE is the usual); alpha 0 to 1.
	 * POST: The ring may be drawn; g's paint and stroke are as they were.
	 * RETURN: true if it was drawn
	 * THROWS: Nothing.
	 */
	public boolean groundRing(Graphics2D g, double x, double y, double z, double radius, float line, int rgb,
		double alpha)
	{
		if (!(radius > 0) || !(alpha > 0) || !(line >= 0))
		{
			return false;
		}
		Path2D path = groundOval(x, y, z, radius, radius, 0, GROUND_RING_POINTS);
		if (path == null)
		{
			return false;
		}
		Paint paint = g.getPaint();
		Stroke stroke = g.getStroke();
		g.setStroke(new BasicStroke(line));
		g.setColor(Colours.colour(rgb, alpha));
		g.draw(path);
		g.setStroke(stroke);
		g.setPaint(paint);
		return true;
	}

	/**
	 * WHAT: A soft shadow or glow on the ground under something in the air.
	 * FUNCTION: Projects the spot straight below (height 0) and hands it to groundShadowAt(). Skips it if the ground
	 * spot doesn't project.
	 * WHY: A falling leaf or a firefly with something under it sits in the world instead of floating on the screen.
	 * PRE: As groundShadowAt(). A plugin that hides things behind walls projects and checks the ground spot itself
	 * and calls groundShadowAt() instead.
	 * POST: As groundShadowAt().
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void groundShadow(Graphics2D g, double x, double y, double z, double radius, int rgb, double strength)
	{
		Point2D below = projector.project(x, y, 0);
		if (below == null)
		{
			return;
		}
		groundShadowAt(g, below.getX(), below.getY(), z, radius, rgb, strength);
	}

	/**
	 * WHAT: A soft shadow or glow at a ground spot already on the screen.
	 * FUNCTION: Squashes a soft puff to GROUND_FLAT of its width at (belowX, belowY) and fades it the higher z is,
	 * gone at SHADOW_HEIGHT.
	 * WHY: Lets a plugin check the ground spot against its walls first, as World does.
	 * PRE: g is in plain screen pixels (a plugin that has scaled g for zoom puts its plain transform back first, as
	 * World does); z is the height above the ground in local units; radius in pixels; strength 0 to 1.
	 * POST: The shadow may be drawn; g's transform and settings are as they were.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void groundShadowAt(Graphics2D g, double belowX, double belowY, double z, double radius, int rgb,
		double strength)
	{
		double faded = strength * (1 - Motion.clamp(z / SHADOW_HEIGHT));
		if (!(faded > 0) || !(radius > 0))
		{
			return;
		}
		AffineTransform before = g.getTransform();
		g.translate(belowX, belowY);
		g.scale(1, GROUND_FLAT);
		glow.soft(g, 0, 0, radius, rgb, faded);
		g.setTransform(before);
	}

	/**
	 * WHAT: How many pixels one local unit covers at a spot, measured sideways to the camera.
	 * FUNCTION: Projects the spot moved LENS_STEP along (sideX, sideY) and divides the sideways (x) screen distance
	 * by LENS_STEP. Returns 0 if that spot doesn't project.
	 * WHY: The zoom reading lensScale() needs. Measuring sideways to the camera keeps it steady as the camera turns.
	 * PRE: (screenX, screenY) is where (x, y, z) is on screen; (sideX, sideY) is a unit direction across the view,
	 * such as World's camera (cos, sin) of the yaw.
	 * POST: Nothing changes.
	 * RETURN: pixels per local unit, or 0
	 * THROWS: Nothing.
	 */
	public double pixelsPerUnit(double x, double y, double z, double screenX, double screenY, double sideX,
		double sideY)
	{
		Point2D side = projector.project(x + LENS_STEP * sideX, y + LENS_STEP * sideY, z);
		return side == null ? 0 : Math.abs(side.getX() - screenX) / LENS_STEP;
	}

	/**
	 * WHAT: How much to scale a shape drawn in pixels so it keeps its size in the world as the camera zooms.
	 * FUNCTION: pixelsPerUnit over LENS_REFERENCE, kept between LENS_MIN and LENS_MAX. With no reading (0, below
	 * or NaN) it's 1.
	 * WHY: A leaf drawn at a fixed pixel size looks huge zoomed out and tiny zoomed in; the bounds stop it going
	 * unreadable at either end.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the scale, LENS_MIN to LENS_MAX
	 * THROWS: Nothing.
	 */
	public static double lensScale(double pixelsPerUnit)
	{
		if (!(pixelsPerUnit > 0))
		{
			return 1;
		}
		return Math.max(LENS_MIN, Math.min(LENS_MAX, pixelsPerUnit / LENS_REFERENCE));
	}
}
