from pybricks.tools import wait

def run2(hub, robot, left_motor, right_motor, attachment_motor_left, attachment_motor_right):
    drive_base = robot
    attachment_back_ = attachment_motor_left
    attacmemt_front_ = attachment_motor_right
    # The main program starts here.
    drive_base.settings(straight_speed=500)
    drive_base.straight(-680)
    drive_base.turn(45)
    drive_base.straight(-130)
    #dump the keystone species
    attachment_back_.run_angle(400, -300)
    wait(500)
    attachment_back_.run_angle(400, 100)
    #back up 
    drive_base.straight(80)
    # do the cane mission
    drive_base.turn(-135)
    drive_base.settings(straight_speed=400)
    drive_base.straight(90)
    drive_base.settings(straight_speed=200)
    # lift the cane
    attacmemt_front_.run_angle(speed=500, rotation_angle=100)

    drive_base.straight(-90)
    drive_base.turn(90)
    # go back home
    drive_base.settings(straight_speed=800)
    drive_base.straight(800)
